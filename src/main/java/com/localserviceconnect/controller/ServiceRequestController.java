package com.localserviceconnect.controller;

import com.localserviceconnect.dto.CancelRequestDto;
import com.localserviceconnect.dto.CreateServiceRequestDto;
import com.localserviceconnect.dto.ServiceRequestResponseDto;
import com.localserviceconnect.service.ServiceRequestService;


import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/requests")
public class ServiceRequestController {

    private final ServiceRequestService serviceRequestService;

    public ServiceRequestController(ServiceRequestService serviceRequestService) {
        this.serviceRequestService = serviceRequestService;
    }

    @PostMapping
    public ResponseEntity<ServiceRequestResponseDto> createRequest(@Valid @RequestBody CreateServiceRequestDto requestDto,
                                                                   Principal principal) {
        ServiceRequestResponseDto response = serviceRequestService.createRequest(requestDto, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my")
    public ResponseEntity<List<ServiceRequestResponseDto>> getMyRequests(Principal principal) {
        return ResponseEntity.ok(serviceRequestService.getMyRequests(principal.getName()));
    }

    @PutMapping("/{requestId}")
    public ResponseEntity<ServiceRequestResponseDto> updateRequest(@PathVariable Long requestId,
                                                                   @Valid @RequestBody CreateServiceRequestDto requestDto,
                                                                   Principal principal) {
        return ResponseEntity.ok(serviceRequestService.updateRequest(requestId, requestDto, principal.getName()));
    }

    @DeleteMapping("/{requestId}")
    public ResponseEntity<Void> deleteRequest(@PathVariable Long requestId, Principal principal) {
        serviceRequestService.deleteRequest(requestId, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{requestId}/confirm")
    public ResponseEntity<ServiceRequestResponseDto> confirmCompletion(@PathVariable Long requestId, Principal principal) {
        return ResponseEntity.ok(serviceRequestService.confirmCompletion(requestId, principal.getName()));
    }

    @PutMapping("/{requestId}/report-issue")
    public ResponseEntity<ServiceRequestResponseDto> reportIssue(@PathVariable Long requestId, Principal principal) {
        return ResponseEntity.ok(serviceRequestService.reportIssue(requestId, principal.getName()));
    }

    @PutMapping("/{requestId}/cancel")
    public ResponseEntity<Void> cancelRequest(@PathVariable Long requestId,
                                              @RequestBody CancelRequestDto dto,
                                              Principal principal) {
        serviceRequestService.cancelRequest(requestId, dto.reason(), principal.getName());
        return ResponseEntity.noContent().build();
    }


    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
