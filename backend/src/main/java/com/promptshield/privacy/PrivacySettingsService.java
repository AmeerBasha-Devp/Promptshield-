package com.promptshield.privacy;

import com.promptshield.entity.PrivacySettings;
import com.promptshield.entity.User;
import com.promptshield.repository.PrivacySettingsRepository;
import com.promptshield.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PrivacySettingsService {
    private final UserRepository users;
    private final PrivacySettingsRepository settings;

    public PrivacySettingsService(UserRepository users, PrivacySettingsRepository settings) {
        this.users = users;
        this.settings = settings;
    }

    @Transactional
    public PrivacySettingsResponse get(String email) {
        User owner = requireUser(email);
        PrivacySettings value = settings.findByUser_Id(owner.getId()).orElseGet(() -> settings.save(new PrivacySettings(owner)));
        return response(value);
    }

    @Transactional
    public PrivacySettingsResponse update(String email, PrivacySettingsRequest request) {
        User owner = requireUser(email);
        PrivacySettings value = settings.findByUser_Id(owner.getId()).orElseGet(() -> new PrivacySettings(owner));
        value.setMode(request.mode());
        value.setReviewBeforeSend(request.reviewBeforeSend());
        return response(settings.save(value));
    }

    private User requireUser(String email) {
        return users.findByEmail(email).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User session is invalid"));
    }

    private static PrivacySettingsResponse response(PrivacySettings settings) {
        return new PrivacySettingsResponse(settings.getMode(), settings.isReviewBeforeSend(), settings.getUpdatedAt());
    }
}
