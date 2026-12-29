package com.example.swiftroute.shared.application.service;

import com.example.swiftroute.shared.application.port.UserRepository;
import com.example.swiftroute.shared.domain.Role;
import com.example.swiftroute.shared.domain.User;
import com.example.swiftroute.shared.infrastructure.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public void register(String email, String password) {
        if (userRepository.existsByEmail(email)) {
            throw new IllegalStateException("Email is already registered");
        }
        String encodedPassword = passwordEncoder.encode(password);
        User user = User.register(email, encodedPassword, Role.CUSTOMER);
        userRepository.save(user);
    }

    public String login(String email, String password) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, password));
        User user = (User) authentication.getPrincipal();
        return jwtTokenProvider.generateToken(user);
    }
}