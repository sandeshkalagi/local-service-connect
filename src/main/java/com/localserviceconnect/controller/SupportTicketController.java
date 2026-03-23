package com.localserviceconnect.controller;

import com.localserviceconnect.dto.SupportTicketCreateRequest;
import com.localserviceconnect.dto.SupportTicketResponse;
import com.localserviceconnect.service.SupportTicketService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/support/tickets")
public class SupportTicketController {

    private final SupportTicketService supportTicketService;

    public SupportTicketController(SupportTicketService supportTicketService) {
        this.supportTicketService = supportTicketService;
    }

    @PostMapping
    public ResponseEntity<SupportTicketResponse> createTicket(@Valid @RequestBody SupportTicketCreateRequest request,
                                                              Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(supportTicketService.createTicket(principal.getName(), request));
    }

    @GetMapping("/my")
    public ResponseEntity<List<SupportTicketResponse>> getMyTickets(Principal principal) {
        return ResponseEntity.ok(supportTicketService.getMyTickets(principal.getName()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
