package dev.saberlabs.give_me_the_code.controller.user;

/** The public shape of a {@link dev.saberlabs.give_me_the_code.model.User}'s own profile; never includes the password hash. */
public record UserProfileDto(Long id, String username, String email, String leetcodeUsername) {
}
