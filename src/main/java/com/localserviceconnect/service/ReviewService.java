package com.localserviceconnect.service;

import com.localserviceconnect.dto.ProviderReviewSummaryDto;
import com.localserviceconnect.dto.ReviewDto;
import com.localserviceconnect.entity.Review;
import com.localserviceconnect.entity.ServiceRequest;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.RequestStatus;
import com.localserviceconnect.enums.Role;
import com.localserviceconnect.repository.ReviewRepository;
import com.localserviceconnect.repository.ServiceRequestRepository;
import com.localserviceconnect.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final UserRepository userRepository;

    public ReviewService(ReviewRepository reviewRepository, ServiceRequestRepository serviceRequestRepository, UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.userRepository = userRepository;
    }

    public ReviewDto submitReview(Long requestId, String reviewerEmail, Role reviewerRole, Integer rating, String comment) {
        User reviewer = userRepository.findByEmail(reviewerEmail)
                .orElseThrow(() -> new IllegalArgumentException("Reviewer not found."));

        if (reviewer.getRole() != reviewerRole) {
            throw new IllegalArgumentException("Role mismatch.");
        }

        ServiceRequest request = serviceRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Request not found."));

        if (request.getStatus() != RequestStatus.COMPLETED) {
            throw new IllegalArgumentException("Can only review completed requests.");
        }

        if (rating == null || rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }

        String reviewType = reviewerRole.name();
        if (reviewRepository.findByServiceRequestIdAndReviewerIdAndReviewType(requestId, reviewer.getId(), reviewType).isPresent()) {
            throw new IllegalArgumentException("You have already reviewed this request.");
        }

        if (reviewerRole == Role.CUSTOMER) {
            if (request.getCustomer() == null || !request.getCustomer().getId().equals(reviewer.getId())) {
                throw new IllegalArgumentException("Customers can review only their own completed requests.");
            }
            if (request.getProvider() == null) {
                throw new IllegalArgumentException("Cannot review before a provider is assigned.");
            }
        } else if (reviewerRole == Role.PROVIDER) {
            if (request.getProvider() == null || !request.getProvider().getId().equals(reviewer.getId())) {
                throw new IllegalArgumentException("Providers can review only their own completed jobs.");
            }
        }

        Review review = new Review();
        review.setServiceRequest(request);
        review.setReviewer(reviewer);
        review.setRating(rating);
        review.setComment(comment == null ? null : comment.trim());
        review.setReviewType(reviewType);

        Review saved = reviewRepository.save(review);

        if (reviewerRole == Role.CUSTOMER) {
            request.setCustomerReview(saved);
        } else if (reviewerRole == Role.PROVIDER) {
            request.setProviderReview(saved);
        }
        serviceRequestRepository.save(request);

        return mapToDto(saved);
    }

    public List<ReviewDto> getReviewsForRequest(Long requestId) {
        return reviewRepository.findByServiceRequestId(requestId).stream().map(this::mapToDto).toList();
    }

    public List<ReviewDto> getUserReviews(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
        return reviewRepository.findByReviewerIdOrderByCreatedAtDesc(user.getId()).stream().map(this::mapToDto).toList();
    }

    public ProviderReviewSummaryDto getProviderReviewSummary(String userEmail) {
        User provider = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));

        if (provider.getRole() != Role.PROVIDER) {
            throw new IllegalArgumentException("Only providers can view provider review summary.");
        }

        List<ReviewDto> reviews = reviewRepository
                .findByProviderIdAndReviewTypeOrderByCreatedAtDesc(provider.getId(), Role.CUSTOMER.name())
                .stream()
                .map(this::mapToDto)
                .toList();

        Double average = reviewRepository.getAverageRatingForProviderAndReviewType(provider.getId(), Role.CUSTOMER.name());
        if (average != null) {
            average = Math.round(average * 10.0) / 10.0;
        }

        List<ReviewDto> recent = reviews.size() <= 10 ? reviews : reviews.subList(0, 10);
        return new ProviderReviewSummaryDto(
                average,
                (long) reviews.size(),
                recent
        );
    }

    private ReviewDto mapToDto(Review review) {
        return new ReviewDto(
                review.getId(),
                review.getServiceRequest().getId(),
                review.getReviewer().getName(),
                review.getRating(),
                review.getComment(),
                review.getReviewType(),
                review.getServiceRequest().getCategory() != null ? review.getServiceRequest().getCategory().getName() : null,
                review.getServiceRequest().getCustomer() != null ? review.getServiceRequest().getCustomer().getName() : null,
                review.getServiceRequest().getProvider() != null ? review.getServiceRequest().getProvider().getName() : null,
                review.getCreatedAt()
        );
    }
}

