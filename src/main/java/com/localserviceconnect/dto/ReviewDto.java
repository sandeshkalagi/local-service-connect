package com.localserviceconnect.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ReviewDto {
    private Long id;
    private Long serviceRequestId;
    private String reviewerName;
    private Integer rating;
    private String comment;
    private String reviewType;
    private String categoryName;
    private String customerName;
    private String providerName;
    private LocalDateTime createdAt;
}

