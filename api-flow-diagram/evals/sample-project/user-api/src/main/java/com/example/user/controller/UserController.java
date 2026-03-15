package com.example.user.controller;

import com.example.user.service.UserService;
import com.example.user.dto.RegisterRequest;
import com.example.user.dto.RegisterResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = userService.registerUser(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RegisterResponse> getUser(@PathVariable Long id) {
        RegisterResponse response = userService.getUserById(id);
        return ResponseEntity.ok(response);
    }
}
