package com.example.yetanotherchat.repository;

import com.example.yetanotherchat.domain.UserEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    List<UserEntity> findAllByOrderByUsernameAsc();

    Optional<UserEntity> findByUsernameIgnoreCase(String username);

    List<UserEntity> findTop20ByUsernameContainingIgnoreCaseOrDisplayNameContainingIgnoreCaseOrderByUsernameAsc(
            String usernameQuery,
            String displayNameQuery
    );
}
