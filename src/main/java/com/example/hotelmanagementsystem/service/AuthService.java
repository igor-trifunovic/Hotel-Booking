package com.example.hotelmanagementsystem.service;

import com.example.hotelmanagementsystem.dto.AuthResponse;
import com.example.hotelmanagementsystem.dto.LoginRequest;
import com.example.hotelmanagementsystem.dto.RegistrationRequest;
import com.example.hotelmanagementsystem.enums.Role;
import com.example.hotelmanagementsystem.exception.ConflictException;
import com.example.hotelmanagementsystem.model.User;
import com.example.hotelmanagementsystem.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JWTService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthResponse login(LoginRequest request) {

        // Throws BadCredentialsException for both an unknown email and a wrong
        // password, so the response never reveals which one it was.
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(), request.password()));

        // Authentication succeeded, so the user must exist.
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user " + request.email() + " is missing from the database."));

        String token = jwtService.generateToken(user);

        return new AuthResponse(token);

    }

    public void register(RegistrationRequest request) {

        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new ConflictException("Email already exists.");
        }

        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .role(Role.USER)
                .build();

        userRepository.save(user);

    }

}