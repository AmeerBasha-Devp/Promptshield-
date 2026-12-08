package com.promptshield.service;

import com.promptshield.entity.RevokedToken;
import com.promptshield.repository.RevokedTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Logout strategy: JWTs are stateless, so we cannot "delete" one. Instead we remember the jti of
 * logged-out tokens until they would expire anyway, and the filter rejects those.
 */
@Service
public class TokenBlacklistService {

    private static final Logger log = LoggerFactory.getLogger(TokenBlacklistService.class);

    private final RevokedTokenRepository repo;

    public TokenBlacklistService(RevokedTokenRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void revoke(String jti, Instant expiresAt) {
        if (!repo.existsById(jti)) {
            repo.save(new RevokedToken(jti, expiresAt));
        }
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String jti) {
        return jti != null && repo.existsById(jti);
    }

    /** Hourly cleanup so the table does not grow forever. */
    @Scheduled(fixedRate = 3_600_000)
    @Transactional
    public void purgeExpired() {
        int removed = repo.deleteExpired(Instant.now());
        if (removed > 0) {
            log.info("Purged {} expired revoked tokens", removed);
        }
    }
}
