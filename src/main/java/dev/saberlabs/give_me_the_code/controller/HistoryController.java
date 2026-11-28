package dev.saberlabs.give_me_the_code.controller;

import dev.saberlabs.give_me_the_code.model.UserHistory;
import dev.saberlabs.give_me_the_code.service.HistoryService;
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

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final HistoryService historyService;
    private final UserHistoryModelAssembler userHistoryModelAssembler;

    public HistoryController(HistoryService historyService, UserHistoryModelAssembler userHistoryModelAssembler) {
        this.historyService = historyService;
        this.userHistoryModelAssembler = userHistoryModelAssembler;
    }

    @PostMapping
    public ResponseEntity<EntityModel<UserHistoryDto>> record(@AuthenticationPrincipal UserDetails principal,
                                                                @Valid @RequestBody RecordAttemptRequest request) {
        UserHistory saved = historyService.recordAttempt(principal.getUsername(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(userHistoryModelAssembler.toModel(saved));
    }

    @GetMapping("/me")
    public PagedModel<EntityModel<UserHistoryDto>> myHistory(@AuthenticationPrincipal UserDetails principal,
                                                                @PageableDefault(size = 20) Pageable pageable) {
        Page<UserHistory> page = historyService.historyFor(principal.getUsername(), pageable);
        var content = page.getContent().stream().map(userHistoryModelAssembler::toModel).toList();
        var metadata = new PagedModel.PageMetadata(
                page.getSize(), page.getNumber(), page.getTotalElements(), page.getTotalPages());
        return PagedModel.of(content, metadata);
    }

    @GetMapping("/me/stats")
    public HistoryStats myStats(@AuthenticationPrincipal UserDetails principal) {
        return historyService.statsFor(principal.getUsername());
    }
}
