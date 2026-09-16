package com.example.swiftroute.shared.domain;

import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class User implements UserDetails {
    private UUID id;
    private String email;
    private String password;
    private Role role;
    private Instant createdAt;

    protected User(){

    }

    private User(UUID id, String email, String password, Role role, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.password = password;
        this.role = role;
        this.createdAt = createdAt;
    }

    public static User register(String email, String password, Role role) {

        if (email == null || email.isBlank())
            throw new IllegalArgumentException("Email is required");
        else{
            User user = new User();
            user.id = UUID.randomUUID();
            user.email = email;
            user.password = password;
            user.role = role;
            user.createdAt = Instant.now();
            return user;
        }
    }

    public static User reconstitute(UUID id, String email, String password,
                                    Role role, Instant createdAt) {
        User user = new User();
        user.id = id;
        user.email = email;
        user.password = password;
        user.role = role;
        user.createdAt = createdAt;
        return user;
    }

    public UUID getId() {
        return id;
    }

    public Role getRole(){
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(
                new SimpleGrantedAuthority("ROLE_" + role.name())
        );
    }

    @Override
    public @Nullable String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
