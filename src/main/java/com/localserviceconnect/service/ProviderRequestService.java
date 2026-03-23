package com.localserviceconnect.service;

import com.localserviceconnect.dto.ServiceRequestResponseDto;
import com.localserviceconnect.entity.ServiceCategory;
import com.localserviceconnect.entity.ServiceRequest;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.RequestStatus;
import com.localserviceconnect.enums.Role;
import com.localserviceconnect.repository.ServiceRequestRepository;
import com.localserviceconnect.repository.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProviderRequestService {

    private final ServiceRequestRepository serviceRequestRepository;
    private final UserRepository userRepository;
    private final ProviderVerificationService providerVerificationService;

    public ProviderRequestService(ServiceRequestRepository serviceRequestRepository,
                                  UserRepository userRepository,
                                  ProviderVerificationService providerVerificationService) {
        this.serviceRequestRepository = serviceRequestRepository;
        this.userRepository = userRepository;
        this.providerVerificationService = providerVerificationService;
    }

public List<ServiceRequestResponseDto> getAvailableRequests(String userEmail) {
        User provider = loadProvider(userEmail);

        ServiceCategory category = provider.getServiceCategory();

        if (category == null) {
            throw new IllegalArgumentException("Provider must have a service category.");
        }

        return serviceRequestRepository.findByCategoryAndStatusOrderByCreatedAtAsc(category, RequestStatus.REQUESTED)
                .stream()


                .filter(serviceRequest -> serviceRequest.getSkippedProviders().stream()
                        .noneMatch(skipped -> skipped.getId().equals(provider.getId())))
                .filter(serviceRequest -> isWithinProviderRadius(provider, serviceRequest))
                .map(serviceRequest -> mapToDto(serviceRequest, provider))
                .toList();
    }

    public List<ServiceRequestResponseDto> getMyAssignedRequests(String userEmail) {
        User provider = loadProvider(userEmail);

        return serviceRequestRepository.findByProviderOrderByCreatedAtDesc(provider)
                .stream()
                .map(serviceRequest -> mapToDto(serviceRequest, provider))
                .toList();
    }

    @Transactional
    public ServiceRequestResponseDto acceptRequest(Long requestId, String userEmail) {
        User provider = loadProvider(userEmail);
        ServiceRequest serviceRequest = serviceRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Service request not found."));

        if (provider.getServiceCategory() == null) {
            throw new IllegalArgumentException("Provider must have a service category.");
        }

        if (!serviceRequest.getCategory().getId().equals(provider.getServiceCategory().getId())) {
            throw new IllegalArgumentException("Provider cannot accept requests from another category.");
        }

        if (serviceRequest.getStatus() != RequestStatus.REQUESTED) {
            throw new IllegalArgumentException("Only requested jobs can be accepted.");
        }

        serviceRequest.setProvider(provider);
        serviceRequest.setStatus(RequestStatus.ACCEPTED);

        return mapToDto(serviceRequestRepository.save(serviceRequest), provider);
    }

    public ServiceRequestResponseDto startRequest(Long requestId, String userEmail) {
        User provider = loadProvider(userEmail);
        ServiceRequest serviceRequest = serviceRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Service request not found."));

        validateAssignedProvider(serviceRequest, provider);

        if (serviceRequest.getStatus() != RequestStatus.ACCEPTED) {
            throw new IllegalArgumentException("Only accepted jobs can be started.");
        }

        serviceRequest.setStatus(RequestStatus.IN_PROGRESS);
        if (serviceRequest.getCompletionOtp() == null || serviceRequest.getCompletionOtp().isBlank()) {
            assignNewOtp(serviceRequest);
        }

        return mapToDto(serviceRequestRepository.save(serviceRequest), provider);
    }

    public ServiceRequestResponseDto finishRequest(Long requestId, String otp, String userEmail) {
        User provider = loadProvider(userEmail);
        ServiceRequest serviceRequest = serviceRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Service request not found."));

        validateAssignedProvider(serviceRequest, provider);

        if (serviceRequest.getStatus() != RequestStatus.ACCEPTED
                && serviceRequest.getStatus() != RequestStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Only active jobs can be marked as finished.");
        }

        if (serviceRequest.getCompletionOtp() == null || serviceRequest.getCompletionOtp().isBlank()) {
            throw new IllegalArgumentException("Customer OTP is not ready yet. Ask customer to refresh the request.");
        }

        if (!serviceRequest.getCompletionOtp().equals(otp)) {
            throw new IllegalArgumentException("Invalid completion OTP.");
        }

        serviceRequest.setStatus(RequestStatus.COMPLETED);
        clearOtp(serviceRequest);

        return mapToDto(serviceRequestRepository.save(serviceRequest), provider);
    }

    public void skipRequest(Long requestId, String userEmail) {
        User provider = loadProvider(userEmail);
        ServiceRequest serviceRequest = serviceRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Service request not found."));

        if (provider.getServiceCategory() == null) {
            throw new IllegalArgumentException("Provider must have a service category.");
        }

        if (!serviceRequest.getCategory().getId().equals(provider.getServiceCategory().getId())) {
            throw new IllegalArgumentException("Provider cannot skip requests from another category.");
        }

        if (serviceRequest.getStatus() != RequestStatus.REQUESTED) {
            throw new IllegalArgumentException("Only requested jobs can be skipped.");
        }

        serviceRequest.getSkippedProviders().add(provider);
        serviceRequestRepository.save(serviceRequest);
    }




    private User loadProvider(String userEmail) {
        User provider = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (provider.getRole() != Role.PROVIDER) {
            throw new IllegalArgumentException("Only providers can access provider request APIs.");
        }

        if (!providerVerificationService.isApprovedProvider(provider)) {
            throw new IllegalArgumentException("Provider account is not approved yet. Complete verification and wait for admin approval.");
        }

        return provider;
    }


    private void validateAssignedProvider(ServiceRequest serviceRequest, User provider) {
        if (serviceRequest.getProvider() == null || !serviceRequest.getProvider().getId().equals(provider.getId())) {
            throw new IllegalArgumentException("Provider can only manage their own assigned job.");
        }
    }

    private void assignNewOtp(ServiceRequest serviceRequest) {
        serviceRequest.setCompletionOtp(String.format("%06d", ThreadLocalRandom.current().nextInt(0, 1_000_000)));
        serviceRequest.setCompletionOtpGeneratedAt(LocalDateTime.now());
    }

    private void clearOtp(ServiceRequest serviceRequest) {
        serviceRequest.setCompletionOtp(null);
        serviceRequest.setCompletionOtpGeneratedAt(null);
    }

    private ServiceRequestResponseDto mapToDto(ServiceRequest serviceRequest, User provider) {
        return new ServiceRequestResponseDto(
                serviceRequest.getId(),
                serviceRequest.getCustomer().getId(),
                serviceRequest.getCustomer().getName(),
                serviceRequest.getProvider() != null ? serviceRequest.getProvider().getId() : null,
                serviceRequest.getProvider() != null ? serviceRequest.getProvider().getName() : null,
                serviceRequest.getCategory().getName(),
                serviceRequest.getDescription(),
                serviceRequest.getLocation(),
                serviceRequest.getPublicLocation(),
                serviceRequest.getLatitude(),
                serviceRequest.getLongitude(),
                calculateDistance(provider, serviceRequest),
                serviceRequest.getCompletionOtp(),
                serviceRequest.getStatus().name(),
                serviceRequest.getCreatedAt()
        );
    }


    private boolean isWithinProviderRadius(User provider, ServiceRequest serviceRequest) {
        if (provider.getServiceRadiusKm() == null || provider.getServiceRadiusKm() <= 0) {
            return true;
        }

        Double distance = calculateDistance(provider, serviceRequest);
        if (distance == null) {
            return true;
        }

        return distance <= provider.getServiceRadiusKm();
    }

    private Double calculateDistance(User provider, ServiceRequest serviceRequest) {
        if (provider.getWorkLatitude() == null || provider.getWorkLongitude() == null
                || serviceRequest.getLatitude() == null || serviceRequest.getLongitude() == null) {
            return null;
        }

        double earthRadiusKm = 6371.0;
        double latDistance = Math.toRadians(serviceRequest.getLatitude() - provider.getWorkLatitude());
        double lonDistance = Math.toRadians(serviceRequest.getLongitude() - provider.getWorkLongitude());
        double startLat = Math.toRadians(provider.getWorkLatitude());
        double endLat = Math.toRadians(serviceRequest.getLatitude());

        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(startLat) * Math.cos(endLat)
                * Math.sin(lonDistance / 2) * Math.sin(lonDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Math.round(earthRadiusKm * c * 10.0) / 10.0;
    }
}
