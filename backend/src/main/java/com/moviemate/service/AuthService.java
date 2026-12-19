package com.moviemate.service;

import com.moviemate.config.JwtService;
import com.moviemate.dto.AuthDtos.*;
import com.moviemate.entity.Role;
import com.moviemate.entity.User;
import com.moviemate.entity.enums.RoleName;
import com.moviemate.exception.ConflictException;
import com.moviemate.exception.UnauthorizedException;
import com.moviemate.repository.RoleRepository;
import com.moviemate.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.ROLE_USER)));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPhone(request.phone() != null && !request.phone().isBlank() ? request.phone().trim() : null);
        user.setRoles(Set.of(userRole));

        User saved = userRepository.save(user);
        UserResponse userResp = toUserResponse(saved);
        String token = jwtService.generateToken(saved.getId(), saved.getEmail(), userResp.roles());
        return new AuthResponse("Account created successfully! Welcome to MovieMate.", userResp, token);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password.");
        }

        UserResponse userResp = toUserResponse(user);
        String token = jwtService.generateToken(user.getId(), user.getEmail(), userResp.roles());
        return new AuthResponse("Welcome back, " + user.getFullName() + "!", userResp, token);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User account no longer exists."));
        return toUserResponse(user);
    }

    @Transactional(readOnly = true)
    public User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Please log in to continue."));
    }

    public static UserResponse toUserResponse(User user) {
        List<String> roles = user.getRoles().stream()
                .map(r -> r.getName().name())
                .sorted()
                .toList();
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(), roles);
    }
}
