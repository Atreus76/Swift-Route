package com.example.swiftroute.shared.infrastructure.persistence;

import com.example.swiftroute.shared.domain.Role;
import com.example.swiftroute.shared.domain.User;
import org.springframework.stereotype.Component;

@Component
public class UserConverter {
    public User toDomain(UserPersistence persistence){
        if (persistence == null){
            return null;
        }

        return User.reconstitute(
                persistence.getId(),
                persistence.getEmail(),
                persistence.getPassword(),
                Role.valueOf(persistence.getRole()),
                persistence.getCreatedAt()
        );
    }

    public UserPersistence toPersistence(User user){
        if(user == null){
            return null;
        }

        UserPersistence persistence = new UserPersistence();
        persistence.setId(user.getId());
        persistence.setEmail(user.getUsername());
        persistence.setPassword(user.getPassword());
        persistence.setRole(user.getRole().name());
        persistence.setCreatedAt(user.getCreatedAt());
        return persistence;
    }
}
