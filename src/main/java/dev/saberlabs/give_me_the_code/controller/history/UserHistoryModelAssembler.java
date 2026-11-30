package dev.saberlabs.give_me_the_code.controller.history;

import dev.saberlabs.give_me_the_code.controller.challenge.ChallengeController;
import dev.saberlabs.give_me_the_code.controller.user.UserController;
import dev.saberlabs.give_me_the_code.model.UserHistory;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

@Component
public class UserHistoryModelAssembler implements RepresentationModelAssembler<UserHistory, EntityModel<UserHistoryDto>> {

    @Override
    public EntityModel<UserHistoryDto> toModel(UserHistory history) {
        UserHistoryDto dto = new UserHistoryDto(history.getId(), history.getChallenge().getId(),
                history.getChallenge().getTitle(), history.getChallenge().getDifficulty(), history.isSuccess(),
                history.getVerifiedAgainstLeetCode(), history.getAttemptedAt());

        EntityModel<UserHistoryDto> model = EntityModel.of(dto,
                linkTo(methodOn(ChallengeController.class).byId(history.getChallenge().getId())).withRel("challenge"),
                linkTo(methodOn(HistoryController.class).myHistory(null, null)).withRel("history"));

        // No linked LeetCode account means verification was never attempted, not that it failed.
        // Point the caller at how to fix that instead of just leaving verifiedAgainstLeetCode null.
        if (history.getUser().getLeetcodeUsername() == null) {
            model.add(linkTo(methodOn(UserController.class).linkLeetCodeUsername(null, null))
                    .withRel("add-leetcode-username"));
        }

        return model;
    }
}
