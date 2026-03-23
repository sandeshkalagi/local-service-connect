package com.localserviceconnect.repository;

import com.localserviceconnect.entity.ServiceRequest;
import com.localserviceconnect.entity.ServiceCategory;
import com.localserviceconnect.entity.User;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {

    List<ServiceRequest> findByCustomerOrderByCreatedAtDesc(User customer);

    List<ServiceRequest> findByCategoryAndStatusOrderByCreatedAtAsc(ServiceCategory category, com.localserviceconnect.enums.RequestStatus status);

    List<ServiceRequest> findByProviderOrderByCreatedAtDesc(User provider);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select sr from ServiceRequest sr where sr.id = :requestId")
    Optional<ServiceRequest> findByIdForUpdate(@Param("requestId") Long requestId);
}
