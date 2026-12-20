package com.hustleboardai.service;

import java.time.LocalDateTime;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.hustleboardai.dto.AuthResponse;
import com.hustleboardai.dto.LoginRequest;
import com.hustleboardai.dto.RegisterRequest;
import com.hustleboardai.dto.UserDto;
import com.hustleboardai.exception.CustomExceptions.InvalidCredentialsException;
import com.hustleboardai.exception.CustomExceptions.UserAlreadyExistsException;
import com.hustleboardai.model.Provider;
import com.hustleboardai.model.User;
import com.hustleboardai.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse registerUser(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("User with this email already exists");
        }
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setProvider(Provider.SELF);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        User savedUser = userRepository.save(user);

        String token = jwtService.generateToken(savedUser.getEmail());

        UserDto userDto = new UserDto(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getProvider());

        return new AuthResponse(token, "User registered successfully", userDto);

    }

    public AuthResponse loginUser(LoginRequest request) {
        User user = userRepository.findByEmailAndProvider(request.getEmail(), Provider.SELF)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password");
        }
        String token = jwtService.generateToken(user.getEmail());

        UserDto userDto = new UserDto(user.getId(), user.getName(), user.getEmail(), user.getProvider());

        return new AuthResponse(token, "Login successful", userDto);
    }

    public User getUserByEmail(String email){
        return userRepository.findByEmail(email).orElseThrow(()-> new RuntimeException("User not found"));
    }
    public AuthResponse processOAuthUser(String email, String name, Provider provider, String providerId){
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            user = new User(name, email, provider, providerId);
            user = userRepository.save(user);
        } else {
            user.setName(name);
            user.setUpdatedAt(LocalDateTime.now());
            user = userRepository.save(user);
        }
        String token = jwtService.generateToken(user.getEmail());
        UserDto userDto = new UserDto(
            user.getId(),
            user.getName(),
            user.getEmail(),
            user.getProvider()
        );
        return new AuthResponse(token, "OAuth login successful", userDto);
    }

}
