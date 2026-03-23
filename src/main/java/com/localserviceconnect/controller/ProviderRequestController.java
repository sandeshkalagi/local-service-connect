package com.localserviceconnect.controller;

import com.localserviceconnect.dto.ServiceRequestResponseDto;
import com.localserviceconnect.dto.CompletionOtpRequest;
import com.localserviceconnect.service.ProviderRequestService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/provider/requests")
public class ProviderRequestController {

    private final ProviderRequestService providerRequestService;

    public ProviderRequestController(ProviderRequestService providerRequestService) {
        this.providerRequestService = providerRequestService;
    }

    @GetMapping
    public ResponseEntity<List<ServiceRequestResponseDto>> getAvailableRequests(Principal principal) {
        return ResponseEntity.ok(providerRequestService.getAvailableRequests(principal.getName()));
    }

    @GetMapping("/my")
    public ResponseEntity<List<ServiceRequestResponseDto>> getMyAssignedRequests(Principal principal) {
        return ResponseEntity.ok(providerRequestService.getMyAssignedRequests(principal.getName()));
    }

    @PutMapping("/{requestId}/accept")
    public ResponseEntity<ServiceRequestResponseDto> acceptRequest(@PathVariable Long requestId, Principal principal) {
        return ResponseEntity.ok(providerRequestService.acceptRequest(requestId, principal.getName()));
    }

    @PutMapping("/{requestId}/skip")
    public ResponseEntity<Void> skipRequest(@PathVariable Long requestId, Principal principal) {
        providerRequestService.skipRequest(requestId, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{requestId}/start")
    public ResponseEntity<ServiceRequestResponseDto> startRequest(@PathVariable Long requestId, Principal principal) {
        return ResponseEntity.ok(providerRequestService.startRequest(requestId, principal.getName()));
    }

    @PutMapping("/{requestId}/finish")
    public ResponseEntity<ServiceRequestResponseDto> finishRequest(@PathVariable Long requestId,
                                                                   @Valid @org.springframework.web.bind.annotation.RequestBody CompletionOtpRequest otpRequest,
                                                                   Principal principal) {
        return ResponseEntity.ok(providerRequestService.finishRequest(requestId, otpRequest.otp(), principal.getName()));
    }

    @PutMapping("/{requestId}/complete")
    public ResponseEntity<ServiceRequestResponseDto> completeRequest(@PathVariable Long requestId,
                                                                     @Valid @org.springframework.web.bind.annotation.RequestBody CompletionOtpRequest otpRequest,
                                                                     Principal principal) {
        return ResponseEntity.ok(providerRequestService.finishRequest(requestId, otpRequest.otp(), principal.getName()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
