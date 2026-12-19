package com.promptshield.privacy;

import com.promptshield.entity.PrivacySettings;
import com.promptshield.entity.User;
import com.promptshield.repository.PrivacySettingsRepository;
import com.promptshield.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Optional;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrivacySettingsServiceTest {
    private final User owner = owner();
    private final Map<UUID, PrivacySettings> storedSettings = new HashMap<>();
    private final UserRepository users = proxy(UserRepository.class, (method, args) -> {
        if (method.equals("findByEmail")) return Optional.of(owner);
        throw new UnsupportedOperationException(method);
    });
    private final PrivacySettingsRepository settings = proxy(PrivacySettingsRepository.class, (method, args) -> {
        if (method.equals("findByUser_Id")) return Optional.ofNullable(storedSettings.get((UUID) args[0]));
        if (method.equals("save")) {
            PrivacySettings value = (PrivacySettings) args[0];
            storedSettings.put(value.getUser().getId(), value);
            return value;
        }
        throw new UnsupportedOperationException(method);
    });
    private final PrivacySettingsService service = new PrivacySettingsService(users, settings);

    @Test
    void createsStrictReviewDefaultsForNewUser() {
        var result = service.get("owner@example.test");

        assertEquals(PrivacyMode.STRICT, result.mode());
        assertTrue(result.reviewBeforeSend());
        assertEquals(1, storedSettings.size());
    }

    @Test
    void persistsUpdatedSettingsForAuthenticatedOwner() {
        var result = service.update("owner@example.test", new PrivacySettingsRequest(PrivacyMode.BALANCED, false));

        assertEquals(PrivacyMode.BALANCED, result.mode());
        assertEquals(false, result.reviewBeforeSend());
        assertEquals(1, storedSettings.size());
    }

    private static User owner() {
        User user = new User();
        try {
            var id = User.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(user, UUID.fromString("9f016ced-6f44-459f-9c49-5be7c972dfd9"));
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
        return user;
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Handler handler) {
        InvocationHandler invocation = (proxy, method, args) -> handler.invoke(method.getName(), args);
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, invocation);
    }

    @FunctionalInterface
    private interface Handler { Object invoke(String method, Object[] args); }
}
