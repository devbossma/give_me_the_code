package dev.saberlabs.give_me_the_code.controller.challenge;

import dev.saberlabs.give_me_the_code.model.Challenge;
import dev.saberlabs.give_me_the_code.repository.ChallengeRepository;
import dev.saberlabs.give_me_the_code.service.ChallengeSyncService;
import dev.saberlabs.give_me_the_code.service.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;

@Tag(name = "Challenges", description = "Today's daily LeetCode challenge, and lookups by id")
@RestController
@RequestMapping("/api/challenges")
public class ChallengeController {

    private final ChallengeSyncService challengeSyncService;
    private final ChallengeRepository challengeRepository;
    private final ChallengeModelAssembler challengeModelAssembler;

    public ChallengeController(ChallengeSyncService challengeSyncService, ChallengeRepository challengeRepository,
                                ChallengeModelAssembler challengeModelAssembler) {
        this.challengeSyncService = challengeSyncService;
        this.challengeRepository = challengeRepository;
        this.challengeModelAssembler = challengeModelAssembler;
    }

    /**
     * The daily challenge is the one that is currently active for today, and is the one that
     * the caller should be working on. This is a convenience for the caller to get the daily
     * challenge without having to know the date of the challenge.
     *
     * @return the daily challenge, or 404 if it does not exist
     */
    @GetMapping("/daily")
    public CompletableFuture<ResponseEntity<EntityModel<ChallengeDto>>> daily() {
        return challengeSyncService.getOrFetchTodayAsync()
                .thenApply(challenge -> ResponseEntity.ok(challengeModelAssembler.toModel(challenge)));
    }

    /**
     * This is a convenience for the caller to get the challenge by its ID,
     * which is a monotonically increasing integer that is not tied to any date.
     * The challenge ID is the same as the one used in the LeetCode API,
     * so this allows the caller to get the challenge by its ID without having to know the date of the challenge.
     *
     * @param id the challenge ID, which is a monotonically increasing integer that is not tied to any date
     * @return the challenge with the given ID, or 404 if it does not exist
     */
    @GetMapping("/{id}")
    public EntityModel<ChallengeDto> byId(@PathVariable Long id) {
        Challenge challenge = challengeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No such challenge: " + id));
        return challengeModelAssembler.toModel(challenge);
    }
}
