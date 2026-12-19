package com.promptshield.controller;

import com.promptshield.privacy.PrivacySanitizeRequest;
import com.promptshield.privacy.PrivacySanitizeResponse;
import com.promptshield.privacy.PrivacySanitizationService;
import com.promptshield.privacy.PrivacySettingsRequest;
import com.promptshield.privacy.PrivacySettingsResponse;
import com.promptshield.privacy.PrivacySettingsService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/privacy")
public class PrivacyController {

    private final PrivacySanitizationService sanitizationService;
    private final PrivacySettingsService settingsService;

    public PrivacyController(PrivacySanitizationService sanitizationService, PrivacySettingsService settingsService) {
        this.sanitizationService = sanitizationService;
        this.settingsService = settingsService;
    }

    /** Requires the same Bearer JWT as other protected API routes. */
    @PostMapping("/sanitize")
    public PrivacySanitizeResponse sanitize(@Valid @RequestBody PrivacySanitizeRequest request) {
        return sanitizationService.sanitize(request.text(), request.mode());
    }

    @GetMapping("/settings")
    public PrivacySettingsResponse getSettings(Authentication authentication) {
        return settingsService.get(authentication.getName());
    }

    @PutMapping("/settings")
    public ResponseEntity<PrivacySettingsResponse> updateSettings(Authentication authentication,
                                                                    @Valid @RequestBody PrivacySettingsRequest request) {
        return ResponseEntity.status(HttpStatus.OK).body(settingsService.update(authentication.getName(), request));
    }
}
