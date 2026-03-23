package com.localserviceconnect.entity;

import com.localserviceconnect.enums.Role;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(length = 20)
    private String phoneNumber;

    @Column(length = 20)
    private String gender;

    @Column(length = 255)
    private String addressLine;

    @Column(length = 100)
    private String city;

    @Column(length = 100)
    private String state;

    @Column(length = 20)
    private String postalCode;

    @Column(length = 100)
    private String country;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column
    private String workLocation;

    @Column
    private Double workLatitude;

    @Column
    private Double workLongitude;

    @Column
    private Double serviceRadiusKm;

    @ManyToOne
    @JoinColumn(name = "service_category_id")
    private ServiceCategory serviceCategory;

    @Column(name = "is_available", nullable = false)
    private Boolean isAvailable = true;

    @Column(length = 120)
    private String providerBusinessName;

    @Column(length = 80)
    private String providerGovernmentId;

    @Column(length = 500)
    private String providerServiceProof;

    @Column(length = 1000)
    private String providerBio;

    @Column
    private Integer providerExperienceYears;

    @Column(length = 40)
    private String providerVerificationStatus;

    @Column(length = 1000)
    private String providerVerificationReviewNotes;

    @Column
    private java.time.LocalDateTime providerVerificationSubmittedAt;

    @Column
    private java.time.LocalDateTime providerVerificationReviewedAt;
}
