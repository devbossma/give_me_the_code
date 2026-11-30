package dev.saberlabs.give_me_the_code.controller.challenge;

import dev.saberlabs.give_me_the_code.model.Challenge;
import dev.saberlabs.give_me_the_code.repository.ChallengeRepository;
import dev.saberlabs.give_me_the_code.service.ChallengeSyncService;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.CompletableFuture;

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

    @GetMapping("/daily")
    public CompletableFuture<ResponseEntity<EntityModel<ChallengeDto>>> daily() {
        return challengeSyncService.getOrFetchTodayAsync()
                .thenApply(challenge -> ResponseEntity.ok(challengeModelAssembler.toModel(challenge)));
    }

    @GetMapping("/{id}")
    public EntityModel<ChallengeDto> byId(@PathVariable Long id) {
        Challenge challenge = challengeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No such challenge: " + id));
        return challengeModelAssembler.toModel(challenge);
    }
}
