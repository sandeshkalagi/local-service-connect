package com.localserviceconnect.controller;

import com.localserviceconnect.dto.ProviderReviewSummaryDto;
import com.localserviceconnect.dto.ReviewDto;
import com.localserviceconnect.dto.ReviewSubmitRequest;
import com.localserviceconnect.enums.Role;
import com.localserviceconnect.service.ReviewService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/requests/{requestId}/submit")
    public ResponseEntity<ReviewDto> submitReview(@PathVariable Long requestId,
                                                  Principal principal,
                                                  @Valid @RequestBody ReviewSubmitRequest body) {
        ReviewDto reviewDto = reviewService.submitReview(
                requestId,
                principal.getName(),
                Role.CUSTOMER,
                body.rating(),
                body.comment()
        );
        return ResponseEntity.ok(reviewDto);
    }

    @GetMapping("/requests/{requestId}")
    public ResponseEntity<List<ReviewDto>> getReviewsForRequest(@PathVariable Long requestId) {
        return ResponseEntity.ok(reviewService.getReviewsForRequest(requestId));
    }

    @GetMapping("/my")
    public ResponseEntity<List<ReviewDto>> getMyReviews(Principal principal) {
        return ResponseEntity.ok(reviewService.getUserReviews(principal.getName()));
    }

    @GetMapping("/provider/me")
    public ResponseEntity<ProviderReviewSummaryDto> getProviderReviewSummary(Principal principal) {
        return ResponseEntity.ok(reviewService.getProviderReviewSummary(principal.getName()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}

