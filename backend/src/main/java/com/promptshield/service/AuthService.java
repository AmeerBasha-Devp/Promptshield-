package com.promptshield.service;

import com.promptshield.dto.AuthResponse;
import com.promptshield.dto.LoginRequest;
import com.promptshield.dto.RegisterRequest;
import com.promptshield.dto.UserResponse;
import com.promptshield.entity.Role;
import com.promptshield.entity.User;
import com.promptshield.exception.EmailAlreadyExistsException;
import com.promptshield.repository.UserRepository;
import com.promptshield.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TokenBlacklistService blacklist;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService,
                       TokenBlacklistService blacklist) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.blacklist = blacklist;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = normalize(req.email());
        if (users.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }
        User user = new User();
        user.setName(req.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password())); // BCrypt, never plaintext
        user.setRole(Role.USER); // role is always set server-side, never taken from the request
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Two simultaneous sign-ups: the DB unique constraint is the final safety net.
            throw new EmailAlreadyExistsException();
        }
        return issueToken(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = normalize(req.email());
        // Throws AuthenticationException (-> 401) for wrong password / unknown user / disabled account.
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, req.password()));
        User user = users.findByEmail(email).orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        return issueToken(user);
    }

    /** Revokes the presented token so it cannot be used again, even before it expires. */
    public void logout(String token) {
        try {
            Claims claims = jwtService.parseClaims(token);
            blacklist.revoke(claims.getId(), claims.getExpiration().toInstant());
        } catch (JwtException | IllegalArgumentException e) {
            // Token already invalid/expired: nothing to revoke, logout is still "successful".
        }
    }

    private AuthResponse issueToken(User user) {
        return AuthResponse.bearer(jwtService.generateToken(user), jwtService.getExpirationSeconds(),
                UserResponse.from(user));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
