package dev.saberlabs.give_me_the_code.controller.user;

import dev.saberlabs.give_me_the_code.model.User;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Wraps a {@link User} in a {@code self} link plus a link to add/change the linked LeetCode
 * username - {@code add-leetcode-username} if there isn't one yet, {@code update-leetcode-username} if there is.
 */
@Component
public class UserProfileModelAssembler implements RepresentationModelAssembler<User, EntityModel<UserProfileDto>> {

    @Override
    public EntityModel<UserProfileDto> toModel(User user) {
        UserProfileDto dto = new UserProfileDto(user.getId(), user.getUsername(), user.getEmail(),
                user.getLeetcodeUsername());

        EntityModel<UserProfileDto> model = EntityModel.of(dto,
                linkTo(methodOn(UserController.class).me(null)).withSelfRel());

        String linkRel = user.getLeetcodeUsername() == null ? "add-leetcode-username" : "update-leetcode-username";
        model.add(linkTo(methodOn(UserController.class).linkLeetCodeUsername(null, null)).withRel(linkRel));

        return model;
    }
}
