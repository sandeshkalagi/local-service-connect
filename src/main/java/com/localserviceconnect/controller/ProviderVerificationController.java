package com.localserviceconnect.controller;

import com.localserviceconnect.dto.ProviderVerificationRequest;
import com.localserviceconnect.dto.ProviderVerificationResponse;
import com.localserviceconnect.service.ProviderVerificationService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/provider/verification")
public class ProviderVerificationController {

    private final ProviderVerificationService providerVerificationService;

    public ProviderVerificationController(ProviderVerificationService providerVerificationService) {
        this.providerVerificationService = providerVerificationService;
    }

    @GetMapping
    public ResponseEntity<ProviderVerificationResponse> getMyVerification(Principal principal) {
        return ResponseEntity.ok(providerVerificationService.getMyVerification(principal.getName()));
    }

    @PutMapping
    public ResponseEntity<ProviderVerificationResponse> submitVerification(@Valid @RequestBody ProviderVerificationRequest request,
                                                                           Principal principal) {
        return ResponseEntity.ok(providerVerificationService.submitVerification(principal.getName(), request));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
