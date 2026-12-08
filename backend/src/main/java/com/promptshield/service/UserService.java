package com.promptshield.service;

import com.promptshield.dto.UpdateProfileRequest;
import com.promptshield.dto.UserResponse;
import com.promptshield.entity.User;
import com.promptshield.repository.UserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(String email) {
        return UserResponse.from(find(email));
    }

    @Transactional
    public UserResponse updateProfile(String email, UpdateProfileRequest req) {
        User user = find(email);
        user.setName(req.name().trim());
        return UserResponse.from(user); // JPA saves the change automatically at commit
    }

    private User find(String email) {
        return users.findByEmail(email).orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }
}
