package com.example.swiftroute.shared.infrastructure.security;

import com.example.swiftroute.shared.application.port.UserRepository;
import com.example.swiftroute.shared.domain.User;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        // 1. Extract token from Authorization header
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        // 2. Validate token
        if (!jwtTokenProvider.validateToken(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // 3. Extract email from token
            String email = jwtTokenProvider.extractEmail(token);

            // Avoid overwriting an existing authentication
            if (SecurityContextHolder.getContext().getAuthentication() == null) {

                // 4. Load user from database
                User user = userRepository.findByEmail(email)
                        .orElseThrow(() ->
                                new IllegalStateException("User not found")
                        );

                // 5. Create authentication object
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                user,
                                null,
                                user.getAuthorities()
                        );

                // 6. Set authentication in SecurityContext
                SecurityContextHolder.getContext()
                        .setAuthentication(authentication);
            }

        } catch (Exception exception) {
            // Invalid token or user lookup failure.
            // Continue without authentication.
            SecurityContextHolder.clearContext();
        }

        // 7. Continue filter chain
        filterChain.doFilter(request, response);
    }
}
