package com.localserviceconnect.controller;

import com.localserviceconnect.dto.ProviderProfileRequest;
import com.localserviceconnect.dto.ProviderProfileResponse;
import com.localserviceconnect.service.ProviderProfileService;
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
@RequestMapping("/api/provider/profile")
public class ProviderProfileController {

    private final ProviderProfileService providerProfileService;

    public ProviderProfileController(ProviderProfileService providerProfileService) {
        this.providerProfileService = providerProfileService;
    }

    @GetMapping
    public ResponseEntity<ProviderProfileResponse> getProfile(Principal principal) {
        return ResponseEntity.ok(providerProfileService.getProfile(principal.getName()));
    }

    @PutMapping
    public ResponseEntity<ProviderProfileResponse> updateProfile(@Valid @RequestBody ProviderProfileRequest request,
                                                                 Principal principal) {
        return ResponseEntity.ok(providerProfileService.updateProfile(principal.getName(), request));
    }




    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(exception.getMessage());
    }
}
