package dev.saberlabs.give_me_the_code.controller;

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

        return EntityModel.of(dto,
                linkTo(methodOn(ChallengeController.class).byId(history.getChallenge().getId())).withRel("challenge"),
                linkTo(methodOn(HistoryController.class).myHistory(null, null)).withRel("history"));
    }
}
