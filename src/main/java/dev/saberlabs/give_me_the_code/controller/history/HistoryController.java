package dev.saberlabs.give_me_the_code.controller.history;

import dev.saberlabs.give_me_the_code.controller.user.UserController;
import dev.saberlabs.give_me_the_code.model.UserHistory;
import dev.saberlabs.give_me_the_code.service.HistoryService;
import dev.saberlabs.give_me_the_code.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/** The authenticated caller's own attempt log: recording new attempts, and reading them back. */
@Tag(name = "History", description = "Recording attempts at challenges, and the caller's own history/stats")
@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final HistoryService historyService;
    private final UserService userService;
    private final UserHistoryModelAssembler userHistoryModelAssembler;

    public HistoryController(HistoryService historyService, UserService userService,
                              UserHistoryModelAssembler userHistoryModelAssembler) {
        this.historyService = historyService;
        this.userService = userService;
        this.userHistoryModelAssembler = userHistoryModelAssembler;
    }

    /**
     * Always 201: this is an append-only log, not an upsert, so every call creates a new row even
     * for a challenge already attempted. If the caller has a linked LeetCode username and reports
     * success, this also cross-checks that against their public recent-submissions list.
     *
     * @param principal resolved from the caller's own bearer token, never trusted from the body
     * @param request   which challenge, and whether the caller is reporting success
     * @return 201 with the saved attempt
     * @throws dev.saberlabs.give_me_the_code.service.ResourceNotFoundException 404 if the challengeId doesn't exist
     */
    @PostMapping
    public ResponseEntity<EntityModel<UserHistoryDto>> record(@AuthenticationPrincipal UserDetails principal,
                                                                @Valid @RequestBody RecordAttemptRequest request) {
        UserHistory saved = historyService.recordAttempt(principal.getUsername(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(userHistoryModelAssembler.toModel(saved));
    }

    /** @return the caller's own attempts, paginated (standard Spring Data {@code page}/{@code size}/{@code sort}) */
    @GetMapping("/me")
    public PagedModel<EntityModel<UserHistoryDto>> myHistory(@AuthenticationPrincipal UserDetails principal,
                                                                @PageableDefault(size = 20) Pageable pageable) {
        Page<UserHistory> page = historyService.historyFor(principal.getUsername(), pageable);
        var content = page.getContent().stream().map(userHistoryModelAssembler::toModel).toList();
        var metadata = new PagedModel.PageMetadata(
                page.getSize(), page.getNumber(), page.getTotalElements(), page.getTotalPages());
        return PagedModel.of(content, metadata);
    }

    /**
     * Wrapped in {@code EntityModel} rather than returned as a bare record, like every other
     * resource this API exposes. When the caller has never linked a LeetCode username, the
     * verification-related part of these stats cannot be anything but "unknown" for every
     * attempt, so the response carries a link to go fix that instead of just staying silent
     * about it.
     */
    @GetMapping("/me/stats")
    public EntityModel<HistoryStats> myStats(@AuthenticationPrincipal UserDetails principal) {
        HistoryStats stats = historyService.statsFor(principal.getUsername());
        EntityModel<HistoryStats> model = EntityModel.of(stats,
                linkTo(methodOn(HistoryController.class).myStats(null)).withSelfRel());
        if (!userService.hasLinkedLeetCodeUsername(principal.getUsername())) {
            model.add(linkTo(methodOn(UserController.class).linkLeetCodeUsername(null, null))
                    .withRel("add-leetcode-username"));
        }
        return model;
    }
}
