package com.example.swiftroute.shared.infrastructure.persistence;

import com.example.swiftroute.shared.domain.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Optional;
import java.util.UUID;

@Mapper
public interface UserMapper {
    void insert(UserPersistence user);
    int update(UserPersistence user);
    Optional<UserPersistence> findByEmail(@Param("email") String email);
    Optional<UserPersistence> findById(@Param("id") UUID id);
    boolean existsByEmail(String email);
    boolean existsById(UUID id);
}
