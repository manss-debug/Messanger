package com.example.yetanotherchat.service;

import com.example.yetanotherchat.domain.UserEntity;
import com.example.yetanotherchat.repository.UserRepository;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserEntity createUser(String username, String displayName) {
        String normalizedUsername = normalizeRequired(username, "Username is required");
        String normalizedDisplayName = normalizeRequired(displayName, "Display name is required");

        if (userRepository.findByUsernameIgnoreCase(normalizedUsername).isPresent()) {
            throw new IllegalArgumentException("Username already exists: " + normalizedUsername);
        }

        return userRepository.save(new UserEntity(normalizedUsername, normalizedDisplayName));
    }

    public UserEntity updateDisplayName(Long userId, String displayName) {
        UserEntity user = getUser(userId);
        user.setDisplayName(normalizeRequired(displayName, "Display name is required"));
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<UserEntity> searchUsers(String query) {
        String normalized = query == null ? "" : query.trim();
        if (normalized.isEmpty()) {
            return userRepository.findAllByOrderByUsernameAsc();
        }
        return userRepository
                .findTop20ByUsernameContainingIgnoreCaseOrDisplayNameContainingIgnoreCaseOrderByUsernameAsc(
                        normalized,
                        normalized
                );
    }

    @Transactional(readOnly = true)
    public UserEntity getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("User not found: " + userId));
    }

    private String normalizeRequired(String value, String message) {
        String normalized = value == null ? "" : value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return normalized;
    }
}
