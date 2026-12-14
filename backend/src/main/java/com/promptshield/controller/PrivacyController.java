package com.promptshield.controller;

import com.promptshield.privacy.PrivacySanitizeRequest;
import com.promptshield.privacy.PrivacySanitizeResponse;
import com.promptshield.privacy.PrivacySanitizationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/privacy")
public class PrivacyController {

    private final PrivacySanitizationService sanitizationService;

    public PrivacyController(PrivacySanitizationService sanitizationService) {
        this.sanitizationService = sanitizationService;
    }

    /** Requires the same Bearer JWT as other protected API routes. */
    @PostMapping("/sanitize")
    public PrivacySanitizeResponse sanitize(@Valid @RequestBody PrivacySanitizeRequest request) {
        return sanitizationService.sanitize(request.text(), request.mode());
    }
}
