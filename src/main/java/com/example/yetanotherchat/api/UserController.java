package com.example.yetanotherchat.api;

import com.example.yetanotherchat.domain.UserEntity;
import com.example.yetanotherchat.service.UserService;
import java.util.List;
import java.util.stream.Collectors;
import javax.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<ApiModels.UserResponse> searchUsers(@RequestParam(value = "query", required = false) String query) {
        return userService.searchUsers(query)
                .stream()
                .map(ApiModels.UserResponse::from)
                .collect(Collectors.toList());
    }

    @PostMapping
    public ApiModels.UserResponse createUser(@Valid @RequestBody ApiModels.CreateUserRequest request) {
        UserEntity user = userService.createUser(request.getUsername(), request.getDisplayName());
        return ApiModels.UserResponse.from(user);
    }

    @PatchMapping("/{userId}")
    public ApiModels.UserResponse updateUser(
            @PathVariable Long userId,
            @Valid @RequestBody ApiModels.UpdateUserProfileRequest request
    ) {
        UserEntity user = userService.updateDisplayName(userId, request.getDisplayName());
        return ApiModels.UserResponse.from(user);
    }
}
