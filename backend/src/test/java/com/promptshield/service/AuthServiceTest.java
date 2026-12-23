package com.promptshield.service;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.promptshield.dto.LoginRequest;
import com.promptshield.dto.RegisterRequest;
import com.promptshield.entity.Role;
import com.promptshield.entity.User;
import com.promptshield.config.JwtProperties;
import com.promptshield.repository.RevokedTokenRepository;
import com.promptshield.repository.UserRepository;
import com.promptshield.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.slf4j.LoggerFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    @Test
    void registrationAlwaysAssignsUserAndStoresBCryptHash() {
        UserRepository users = mock(UserRepository.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder(4);
        AuthenticationManager authentication = mock(AuthenticationManager.class);
        JwtService jwt = new JwtService(new JwtProperties(TEST_JWT_SECRET, 60));
        TokenBlacklistService blacklist = new TokenBlacklistService(mock(RevokedTokenRepository.class));
        String email = "security-check@example.test";
        String rawPassword = "AuthTestSecret123";
        when(users.existsByEmail(email)).thenReturn(false);
        when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            ReflectionTestUtils.setField(user, "id", java.util.UUID.randomUUID());
            return user;
        });

        AuthService service = new AuthService(users, encoder, authentication, jwt, blacklist);
        var response = service.register(new RegisterRequest("Security Test", email, rawPassword));

        org.mockito.ArgumentCaptor<User> saved = org.mockito.ArgumentCaptor.forClass(User.class);
        org.mockito.Mockito.verify(users).saveAndFlush(saved.capture());
        User user = saved.getValue();
        assertEquals(Role.USER, user.getRole());
        assertNotEquals(rawPassword, user.getPasswordHash());
        assertTrue(user.getPasswordHash().matches("^\\$2[aby]\\$\\d{2}\\$.*"));
        assertTrue(encoder.matches(rawPassword, user.getPasswordHash()));
        assertEquals("USER", response.user().role());
    }

    @Test
    void registrationAndFailedLoginDoNotLogPasswordsOrIssuedToken() {
        Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        root.addAppender(appender);
        try {
            UserRepository users = mock(UserRepository.class);
            PasswordEncoder encoder = new BCryptPasswordEncoder(4);
            AuthenticationManager authentication = mock(AuthenticationManager.class);
            JwtService jwt = new JwtService(new JwtProperties(TEST_JWT_SECRET, 60));
            TokenBlacklistService blacklist = new TokenBlacklistService(mock(RevokedTokenRepository.class));
            String email = "no-log@example.test";
            String registrationPassword = "RegistrationSecret581";
            String loginPassword = "WrongLoginSecret284";
            when(users.existsByEmail(email)).thenReturn(false);
            when(users.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
                User user = invocation.getArgument(0);
                ReflectionTestUtils.setField(user, "id", java.util.UUID.randomUUID());
                return user;
            });
            doThrow(new BadCredentialsException("Invalid credentials"))
                    .when(authentication).authenticate(any());

            AuthService service = new AuthService(users, encoder, authentication, jwt, blacklist);
            var registered = service.register(new RegisterRequest("No Log", email, registrationPassword));
            assertThrows(BadCredentialsException.class,
                    () -> service.login(new LoginRequest(email, loginPassword)));

            String logs = appender.list.stream().map(ILoggingEvent::getFormattedMessage)
                    .reduce("", (left, right) -> left + "\n" + right);
            assertFalse(logs.contains(registrationPassword));
            assertFalse(logs.contains(loginPassword));
            assertFalse(logs.contains(registered.accessToken()));
        } finally {
            root.detachAppender(appender);
            appender.stop();
        }
    }

    private static final String TEST_JWT_SECRET =
            "VGhpc0lzQVNlY3VyZVRlc3RTZWNyZXRLZXlGb3JQcm9tcHRTaGllbGQxMjM=";
}
