package com.localserviceconnect.repository;

import com.localserviceconnect.entity.SupportTicket;
import com.localserviceconnect.entity.User;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, Long> {

    List<SupportTicket> findByReporterOrderByCreatedAtDesc(User reporter);
}
