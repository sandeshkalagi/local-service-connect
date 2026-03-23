package com.localserviceconnect.repository;

import com.localserviceconnect.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByServiceRequestId(Long serviceRequestId);

    Optional<Review> findByServiceRequestIdAndReviewerIdAndReviewType(Long serviceRequestId, Long reviewerId, String reviewType);

    @Query("SELECT r FROM Review r WHERE r.reviewer.id = :userId ORDER BY r.createdAt DESC")
    List<Review> findByReviewerIdOrderByCreatedAtDesc(@Param("userId") Long userId);

    @Query("SELECT r FROM Review r WHERE r.serviceRequest.provider.id = :providerId AND r.reviewType = :reviewType ORDER BY r.createdAt DESC")
    List<Review> findByProviderIdAndReviewTypeOrderByCreatedAtDesc(@Param("providerId") Long providerId,
                                                                   @Param("reviewType") String reviewType);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.serviceRequest.provider.id = :providerId AND r.reviewType = :reviewType")
    Double getAverageRatingForProviderAndReviewType(@Param("providerId") Long providerId,
                                                    @Param("reviewType") String reviewType);
}

