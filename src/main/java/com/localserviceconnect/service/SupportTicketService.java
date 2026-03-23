package com.localserviceconnect.service;

import com.localserviceconnect.dto.SupportTicketCreateRequest;
import com.localserviceconnect.dto.SupportTicketResponse;
import com.localserviceconnect.entity.SupportTicket;
import com.localserviceconnect.entity.User;
import com.localserviceconnect.enums.SupportTicketStatus;
import com.localserviceconnect.repository.SupportTicketRepository;
import com.localserviceconnect.repository.UserRepository;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class SupportTicketService {

    private static final Set<String> ALLOWED_PRIORITIES = Set.of("LOW", "MEDIUM", "HIGH", "URGENT");
    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "ACCOUNT",
            "PAYMENT",
            "TECHNICAL",
            "REQUEST",
            "PROVIDER",
            "OTHER"
    );

    private final SupportTicketRepository supportTicketRepository;
    private final UserRepository userRepository;

    public SupportTicketService(SupportTicketRepository supportTicketRepository,
                                UserRepository userRepository) {
        this.supportTicketRepository = supportTicketRepository;
        this.userRepository = userRepository;
    }

    public SupportTicketResponse createTicket(String reporterEmail, SupportTicketCreateRequest request) {
        User reporter = userRepository.findByEmail(reporterEmail)
                .orElseThrow(() -> new IllegalArgumentException("Reporter not found."));

        String priority = normalizeEnumValue(request.priority(), ALLOWED_PRIORITIES, "Invalid priority.");
        String category = normalizeEnumValue(request.category(), ALLOWED_CATEGORIES, "Invalid category.");

        SupportTicket ticket = new SupportTicket();
        ticket.setReporter(reporter);
        ticket.setReporterRole(reporter.getRole());
        ticket.setSubject(request.subject().trim());
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setRelatedRequestId(request.relatedRequestId());
        ticket.setMessage(request.message().trim());
        ticket.setStatus(SupportTicketStatus.OPEN);
        ticket.setEmailNotified(false);
        ticket.setWhatsappNotified(false);

        SupportTicket saved = supportTicketRepository.save(ticket);
        return mapToResponse(saved);
    }

    public List<SupportTicketResponse> getMyTickets(String reporterEmail) {
        User reporter = userRepository.findByEmail(reporterEmail)
                .orElseThrow(() -> new IllegalArgumentException("Reporter not found."));

        return supportTicketRepository.findByReporterOrderByCreatedAtDesc(reporter)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private String normalizeEnumValue(String raw, Set<String> allowed, String errorMessage) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException(errorMessage);
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace("-", "_").replace(" ", "_");
        if (!allowed.contains(normalized)) {
            throw new IllegalArgumentException(errorMessage);
        }
        return normalized;
    }

    private SupportTicketResponse mapToResponse(SupportTicket ticket) {
        return new SupportTicketResponse(
                ticket.getId(),
                ticket.getReporter().getName(),
                ticket.getReporter().getEmail(),
                ticket.getReporterRole().name(),
                ticket.getSubject(),
                ticket.getCategory(),
                ticket.getPriority(),
                ticket.getRelatedRequestId(),
                ticket.getMessage(),
                ticket.getStatus().name(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }
}
