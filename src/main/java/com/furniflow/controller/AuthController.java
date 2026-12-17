package com.furniflow.controller;

import com.furniflow.dto.RegisterRequest;
import com.furniflow.dto.UserResponse;
import com.furniflow.entity.User;
import com.furniflow.service.UserService;
import com.furniflow.repository.UserRepository;
import org.springframework.security.core.Authentication;
import com.furniflow.exception.ResourceNotFoundException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final UserRepository userRepository;

    public AuthController(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return ResponseEntity.ok(new UserResponse(
                user.getUserId(), user.getName(), user.getPhone(),
                user.getEmail(), user.getRole(), user.getStatus()));
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(
            @RequestBody RegisterRequest request) {

        User user = userService.registerUser(request);

        UserResponse response = new UserResponse(
                user.getUserId(),
                user.getName(),
                user.getPhone(),
                user.getEmail(),
                user.getRole(),
                user.getStatus()
        );

        return ResponseEntity.ok(response);
    }
}