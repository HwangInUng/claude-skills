package com.example.user.service;

import com.example.user.domain.User;
import com.example.user.dto.RegisterRequest;
import com.example.user.dto.RegisterResponse;
import com.example.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final EmailVerificationService emailVerificationService;

    @Transactional
    public RegisterResponse registerUser(RegisterRequest request) {
        // Check for duplicate email
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Email already registered: " + request.getEmail());
        }

        // Create and save new user
        User user = User.builder()
                .email(request.getEmail())
                .username(request.getUsername())
                .passwordHash(hashPassword(request.getPassword()))
                .build();

        User savedUser = userRepository.save(user);

        // Publish async email verification event via Kafka
        emailVerificationService.sendVerificationEmail(savedUser.getId(), savedUser.getEmail());

        return RegisterResponse.builder()
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .message("Registration successful. Please check your email for verification.")
                .build();
    }

    public RegisterResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + id));
        return RegisterResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .build();
    }

    private String hashPassword(String password) {
        // BCrypt hashing logic
        return password; // simplified
    }
}
