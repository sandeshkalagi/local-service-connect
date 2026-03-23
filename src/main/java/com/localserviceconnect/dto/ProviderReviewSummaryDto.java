package com.localserviceconnect.dto;

import java.util.List;

public record ProviderReviewSummaryDto(
        Double averageRating,
        Long totalReviews,
        List<ReviewDto> recentReviews
) {
}
