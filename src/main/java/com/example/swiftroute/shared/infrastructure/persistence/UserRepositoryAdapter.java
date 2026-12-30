package com.example.swiftroute.shared.infrastructure.persistence;

import com.example.swiftroute.shared.application.port.UserRepository;
import com.example.swiftroute.shared.domain.User;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserRepositoryAdapter implements UserRepository {
    private final UserMapper userMapper;
    private final UserConverter userConverter;

    public UserRepositoryAdapter(UserMapper userMapper, UserConverter userConverter) {
        this.userMapper = userMapper;
        this.userConverter = userConverter;
    }


    @Override
    public void save(User user) {
        UserPersistence userPersistence = userConverter.toPersistence(user);
        if(userMapper.existsById(user.getId())){
            userMapper.update(userPersistence);
        }else {
            userMapper.insert(userPersistence);
        }
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return userMapper.findByEmail(email).map(userConverter::toDomain);
    }

    @Override
    public Optional<User> findById(UUID id) {
        return userMapper.findById(id).map(userConverter::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return userMapper.existsByEmail(email);
    }
}
