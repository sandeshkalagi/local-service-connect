package com.localserviceconnect.service;

import com.localserviceconnect.dto.CreateServiceRequestDto;
import com.localserviceconnect.dto.ServiceRequestResponseDto;
import com.localserviceconnect.entity.ServiceCategory;
import com.localserviceconnect.entity.ServiceRequest;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.RequestStatus;
import com.localserviceconnect.enums.Role;
import com.localserviceconnect.repository.ServiceCategoryRepository;
import com.localserviceconnect.repository.ServiceRequestRepository;
import com.localserviceconnect.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

@Service
public class ServiceRequestService {

    private final ServiceRequestRepository serviceRequestRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final UserRepository userRepository;

    public ServiceRequestService(ServiceRequestRepository serviceRequestRepository,
                                 ServiceCategoryRepository serviceCategoryRepository,
                                 UserRepository userRepository) {
        this.serviceRequestRepository = serviceRequestRepository;
        this.serviceCategoryRepository = serviceCategoryRepository;
        this.userRepository = userRepository;
    }

    public ServiceRequestResponseDto createRequest(CreateServiceRequestDto requestDto, String userEmail) {
        User customer = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (customer.getRole() != Role.CUSTOMER) {
            throw new IllegalArgumentException("Only customers can create service requests.");
        }

        Long categoryId = Objects.requireNonNull(requestDto.categoryId(), "categoryId is required");
        ServiceCategory category = serviceCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Selected service category does not exist."));

        ServiceRequest serviceRequest = new ServiceRequest();
        serviceRequest.setCustomer(customer);
        serviceRequest.setProvider(null);
        serviceRequest.setCategory(category);
        serviceRequest.setDescription(requestDto.description());
        serviceRequest.setLocation(requestDto.location());
        serviceRequest.setPublicLocation(requestDto.publicLocation());
        serviceRequest.setLatitude(requestDto.latitude());
        serviceRequest.setLongitude(requestDto.longitude());
        serviceRequest.setStatus(RequestStatus.REQUESTED);
        serviceRequest.setCreatedAt(LocalDateTime.now());

        ServiceRequest savedRequest = serviceRequestRepository.save(serviceRequest);
        return mapToDto(savedRequest);
    }

    public List<ServiceRequestResponseDto> getMyRequests(String userEmail) {
        User customer = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (customer.getRole() != Role.CUSTOMER) {
            throw new IllegalArgumentException("Only customers can view their service requests.");
        }

        return serviceRequestRepository.findByCustomerOrderByCreatedAtDesc(customer)
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    public ServiceRequestResponseDto updateRequest(Long requestId, CreateServiceRequestDto requestDto, String userEmail) {
        User customer = loadCustomer(userEmail);
        ServiceRequest serviceRequest = loadOwnedRequest(requestId, customer);

        if (serviceRequest.getStatus() != RequestStatus.REQUESTED) {
            throw new IllegalArgumentException("Only requested jobs can be edited.");
        }

        Long categoryId = Objects.requireNonNull(requestDto.categoryId(), "categoryId is required");
        ServiceCategory category = serviceCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Selected service category does not exist."));

        serviceRequest.setCategory(category);
        serviceRequest.setDescription(requestDto.description());
        serviceRequest.setLocation(requestDto.location());
        serviceRequest.setPublicLocation(requestDto.publicLocation());
        serviceRequest.setLatitude(requestDto.latitude());
        serviceRequest.setLongitude(requestDto.longitude());

        return mapToDto(serviceRequestRepository.save(serviceRequest));
    }

    public void deleteRequest(Long requestId, String userEmail) {
        User customer = loadCustomer(userEmail);
        ServiceRequest serviceRequest = loadOwnedRequest(requestId, customer);

        if (serviceRequest.getStatus() != RequestStatus.REQUESTED) {
            throw new IllegalArgumentException("Only requested jobs can be deleted.");
        }

        serviceRequestRepository.delete(serviceRequest);
    }




    public ServiceRequestResponseDto confirmCompletion(Long requestId, String userEmail) {
        User customer = loadCustomer(userEmail);
        ServiceRequest serviceRequest = loadOwnedRequest(requestId, customer);

        if (serviceRequest.getStatus() != RequestStatus.AWAITING_CONFIRMATION) {
            throw new IllegalArgumentException("Only finished jobs can be confirmed.");
        }

        serviceRequest.setStatus(RequestStatus.COMPLETED);
        serviceRequest.setCompletionOtp(null);
        serviceRequest.setCompletionOtpGeneratedAt(null);
        return mapToDto(serviceRequestRepository.save(serviceRequest));
    }

    public ServiceRequestResponseDto reportIssue(Long requestId, String userEmail) {
        User customer = loadCustomer(userEmail);
        ServiceRequest serviceRequest = loadOwnedRequest(requestId, customer);

        if (serviceRequest.getStatus() != RequestStatus.AWAITING_CONFIRMATION) {
            throw new IllegalArgumentException("You can report an issue only after provider marks work finished.");
        }

        serviceRequest.setStatus(RequestStatus.IN_PROGRESS);
        serviceRequest.setCompletionOtp(String.format("%06d", java.util.concurrent.ThreadLocalRandom.current().nextInt(0, 1_000_000)));
        serviceRequest.setCompletionOtpGeneratedAt(java.time.LocalDateTime.now());
        return mapToDto(serviceRequestRepository.save(serviceRequest));
    }

    public void cancelRequest(Long requestId, String reason, String userEmail) {
        User customer = loadCustomer(userEmail);
        ServiceRequest serviceRequest = loadOwnedRequest(requestId, customer);

        switch (serviceRequest.getStatus()) {
            case REQUESTED -> {
                serviceRequestRepository.delete(serviceRequest);
                return;
            }
            case ACCEPTED -> {
                serviceRequest.setProvider(null);
                serviceRequest.setStatus(RequestStatus.REQUESTED);
                serviceRequest.setCancelled(false);
                serviceRequest.setCancelReason(null);
                serviceRequest.setCompletionOtp(null);
                serviceRequest.setCompletionOtpGeneratedAt(null);
            }
            default -> throw new IllegalArgumentException("Cancellation is allowed only before work starts.");
        }

        serviceRequestRepository.save(serviceRequest);
    }


    private User loadCustomer(String userEmail) {
        User customer = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (customer.getRole() != Role.CUSTOMER) {
            throw new IllegalArgumentException("Only customers can manage service requests.");
        }

        return customer;
    }

    private ServiceRequest loadOwnedRequest(Long requestId, User customer) {
        Long nonNullRequestId = Objects.requireNonNull(requestId, "requestId is required");
        ServiceRequest serviceRequest = serviceRequestRepository.findById(nonNullRequestId)
                .orElseThrow(() -> new IllegalArgumentException("Service request not found."));

        Long requestCustomerId = Objects.requireNonNull(serviceRequest.getCustomer().getId(), "request customer id missing");
        Long customerId = Objects.requireNonNull(customer.getId(), "customer id missing");
        if (!requestCustomerId.equals(customerId)) {
            throw new IllegalArgumentException("You can only manage your own requests.");
        }

        return serviceRequest;
    }

    private ServiceRequestResponseDto mapToDto(ServiceRequest serviceRequest) {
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
                null,
                serviceRequest.getStatus() == RequestStatus.IN_PROGRESS ? serviceRequest.getCompletionOtp() : null,
                serviceRequest.getStatus().name(),
                serviceRequest.getCreatedAt()
        );
    }

}

