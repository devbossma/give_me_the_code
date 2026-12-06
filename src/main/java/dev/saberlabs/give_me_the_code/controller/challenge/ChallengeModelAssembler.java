package dev.saberlabs.give_me_the_code.controller.challenge;

import dev.saberlabs.give_me_the_code.controller.history.HistoryController;
import dev.saberlabs.give_me_the_code.model.Challenge;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** Wraps a {@link Challenge} in a {@code self} link plus a {@code record-attempt} link to {@code POST /api/history}. */
@Component
public class ChallengeModelAssembler implements RepresentationModelAssembler<Challenge, EntityModel<ChallengeDto>> {

    @Override
    public EntityModel<ChallengeDto> toModel(Challenge challenge) {
        ChallengeDto dto = new ChallengeDto(challenge.getId(), challenge.getLeetcodeQuestionId(),
                challenge.getTitle(), challenge.getTitleSlug(), challenge.getDifficulty(), challenge.getLink(),
                challenge.getContent(), challenge.getChallengeDate());

        return EntityModel.of(dto,
                linkTo(methodOn(ChallengeController.class).byId(challenge.getId())).withSelfRel(),
                linkTo(methodOn(HistoryController.class).record(null, null)).withRel("record-attempt"));
    }
}
