package dev.saberlabs.give_me_the_code.controller.user;

import dev.saberlabs.give_me_the_code.service.UserService;
import jakarta.validation.Valid;
import org.springframework.hateoas.EntityModel;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The authenticated user's own profile. {@code leetcodeUsername} is optional at registration
 * (see {@link dev.saberlabs.give_me_the_code.model.User}), so this is where it gets added or
 * changed afterwards — every other response that would benefit from one but doesn't have one
 * links back here rather than failing.
 */
@RestController
@RequestMapping("/api/me")
public class UserController {

    private final UserService userService;
    private final UserProfileModelAssembler userProfileModelAssembler;

    public UserController(UserService userService, UserProfileModelAssembler userProfileModelAssembler) {
        this.userService = userService;
        this.userProfileModelAssembler = userProfileModelAssembler;
    }

    @GetMapping
    public EntityModel<UserProfileDto> me(@AuthenticationPrincipal UserDetails principal) {
        return userProfileModelAssembler.toModel(userService.getByUsername(principal.getUsername()));
    }

    @PatchMapping("/leetcode-username")
    public EntityModel<UserProfileDto> linkLeetCodeUsername(@AuthenticationPrincipal UserDetails principal,
                                                              @Valid @RequestBody LinkLeetCodeUsernameRequest request) {
        var updated = userService.linkLeetCodeUsername(principal.getUsername(), request.leetcodeUsername());
        return userProfileModelAssembler.toModel(updated);
    }
}
