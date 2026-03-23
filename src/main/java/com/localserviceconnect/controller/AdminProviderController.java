package com.localserviceconnect.controller;

import com.localserviceconnect.dto.AdminProviderReviewRequest;
import com.localserviceconnect.dto.AdminProviderSummaryResponse;
import com.localserviceconnect.service.AdminProviderService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/providers")
public class AdminProviderController {

    private final AdminProviderService adminProviderService;

    public AdminProviderController(AdminProviderService adminProviderService) {
        this.adminProviderService = adminProviderService;
    }

    @GetMapping
    public ResponseEntity<List<AdminProviderSummaryResponse>> getProviders(Principal principal) {
        return ResponseEntity.ok(adminProviderService.getProviderApplications(principal.getName()));
    }

    @PutMapping("/{providerId}/review")
    public ResponseEntity<AdminProviderSummaryResponse> reviewProvider(@PathVariable Long providerId,
                                                                       @Valid @RequestBody AdminProviderReviewRequest request,
                                                                       Principal principal) {
        return ResponseEntity.ok(adminProviderService.reviewProvider(principal.getName(), providerId, request));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
