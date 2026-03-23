package com.localserviceconnect.entity;

import com.localserviceconnect.entity.Review;
import com.localserviceconnect.entity.ServiceCategory;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.RequestStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "service_requests")
@Getter
@Setter
public class ServiceRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne
    @JoinColumn(name = "provider_id")
    private User provider;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private ServiceCategory category;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false)
    private String location;

    @Column(name = "public_location")
    private String publicLocation;

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    @Column(name = "completion_otp", length = 6)
    private String completionOtp;

    @Column(name = "completion_otp_generated_at")
    private LocalDateTime completionOtpGeneratedAt;

    @Column(name = "price_quoted")
    private Double priceQuoted;

    @Column(name = "cancelled", nullable = false)
    private Boolean cancelled = false;

    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    @ManyToOne
    @JoinColumn(name = "customer_review_id")
    private Review customerReview;

    @ManyToOne
    @JoinColumn(name = "provider_review_id")
    private Review providerReview;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @ManyToMany
    @JoinTable(
            name = "service_request_skips",
            joinColumns = @JoinColumn(name = "service_request_id"),
            inverseJoinColumns = @JoinColumn(name = "provider_id")
    )
    private Set<User> skippedProviders = new HashSet<>();
}

