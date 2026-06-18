package com.example.yetanotherchat.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.yetanotherchat.domain.UserEntity;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class UserServiceTest {

    @Autowired
    private UserService userService;

    @Test
    void searchFindsUsersByUsernameAndDisplayName() {
        userService.createUser("neo", "Thomas Anderson");
        userService.createUser("trinity", "Trinity");

        List<UserEntity> byUsername = userService.searchUsers("neo");
        List<UserEntity> byDisplayName = userService.searchUsers("anderson");

        assertThat(byUsername).extracting(UserEntity::getUsername).contains("neo");
        assertThat(byDisplayName).extracting(UserEntity::getUsername).contains("neo");
    }

    @Test
    void updateDisplayNamePersistsNewValue() {
        UserEntity user = userService.createUser("morpheus", "Morpheus");

        UserEntity updatedUser = userService.updateDisplayName(user.getId(), "Captain Morpheus");

        assertThat(updatedUser.getDisplayName()).isEqualTo("Captain Morpheus");
        assertThat(userService.getUser(user.getId()).getDisplayName()).isEqualTo("Captain Morpheus");
    }
}
