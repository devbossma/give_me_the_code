package dev.saberlabs.give_me_the_code.controller.user;

import dev.saberlabs.give_me_the_code.controller.leetcode.LeetCodeProgressController;
import dev.saberlabs.give_me_the_code.controller.leetcode.LeetCodeProgressDto;
import dev.saberlabs.give_me_the_code.service.LeetCodeProgressService;
import dev.saberlabs.give_me_the_code.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.hateoas.EntityModel;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * The authenticated user's own profile. {@code leetcodeUsername} is optional at registration
 * (see {@link dev.saberlabs.give_me_the_code.model.User}), so this is where it gets added or
 * changed afterward — every other response that would benefit from one but doesn't have one
 * links back here rather than failing.
 */
@Tag(name = "Me", description = "The caller's own profile: linking a LeetCode username and checking real progress")
@RestController
@RequestMapping("/api/me")
public class UserController {

    private final UserService userService;
    private final UserProfileModelAssembler userProfileModelAssembler;
    private final LeetCodeProgressService leetCodeProgressService;

    public UserController(UserService userService, UserProfileModelAssembler userProfileModelAssembler,
                           LeetCodeProgressService leetCodeProgressService) {
        this.userService = userService;
        this.userProfileModelAssembler = userProfileModelAssembler;
        this.leetCodeProgressService = leetCodeProgressService;
    }

    /** @return the caller's own profile, resolved from their bearer token */
    @GetMapping
    public EntityModel<UserProfileDto> me(@AuthenticationPrincipal UserDetails principal) {
        return userProfileModelAssembler.toModel(userService.getByUsername(principal.getUsername()));
    }

    @Operation(summary = "Link (or change) the LeetCode username this account claims",
            description = "LeetCode has no official account-linking/OAuth API, so this is never "
                    + "verified against LeetCode itself - any username can be claimed on good "
                    + "faith. The one thing this does enforce: the same leetcodeUsername can't be "
                    + "linked to two different accounts of this app at once (409 Conflict if it "
                    + "already is). Re-linking the same value to your own account is always fine.")
    @PatchMapping("/leetcode-username")
    public EntityModel<UserProfileDto> linkLeetCodeUsername(@AuthenticationPrincipal UserDetails principal,
                                                              @Valid @RequestBody LinkLeetCodeUsernameRequest request) {
        var updated = userService.linkLeetCodeUsername(principal.getUsername(), request.leetcodeUsername());
        return userProfileModelAssembler.toModel(updated);
    }

    /**
     * A convenience for the caller's own linked account: resolves to the same public lookup
     * {@link LeetCodeProgressController} exposes for any username, so {@code self} is this route
     * while {@code public-progress} is the canonical, shareable one.
     */
    @GetMapping("/leetcode-progress")
    public EntityModel<LeetCodeProgressDto> myLeetCodeProgress(@AuthenticationPrincipal UserDetails principal) {
        String leetcodeUsername = userService.requireLinkedLeetCodeUsername(principal.getUsername());
        LeetCodeProgressDto dto = leetCodeProgressService.progressFor(leetcodeUsername);
        return EntityModel.of(dto,
                linkTo(methodOn(UserController.class).myLeetCodeProgress(null)).withSelfRel(),
                linkTo(methodOn(LeetCodeProgressController.class).progress(leetcodeUsername)).withRel("public-progress"));
    }
}
