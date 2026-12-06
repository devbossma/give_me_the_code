package dev.saberlabs.give_me_the_code.controller.leetcode;

import dev.saberlabs.give_me_the_code.service.LeetCodeProgressService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

/**
 * Public LeetCode profile data for any username, not just the caller's own linked one: this is
 * LeetCode's own public-profile information (no LeetCode-side auth needed for it), so the only
 * access control here is that the caller must already be authenticated against this API.
 */
@Tag(name = "LeetCode Users", description = "Public LeetCode progress/recent-submissions for any username")
@RestController
@RequestMapping("/api/leetcode/users")
public class LeetCodeProgressController {

    private static final int DEFAULT_RECENT_SUBMISSIONS = 20;

    private final LeetCodeProgressService leetCodeProgressService;

    public LeetCodeProgressController(LeetCodeProgressService leetCodeProgressService) {
        this.leetCodeProgressService = leetCodeProgressService;
    }

    /**
     * @param username any public LeetCode username, not just the caller's own linked one
     * @return the per-difficulty solved-count breakdown (cached 5 min; see {@code LeetCodeProgressService})
     * @throws dev.saberlabs.give_me_the_code.service.ResourceNotFoundException 404 if LeetCode has no such username
     */
    @GetMapping("/{username}/progress")
    public EntityModel<LeetCodeProgressDto> progress(@PathVariable String username) {
        LeetCodeProgressDto dto = leetCodeProgressService.progressFor(username);
        return EntityModel.of(dto,
                linkTo(methodOn(LeetCodeProgressController.class).progress(username)).withSelfRel(),
                linkTo(methodOn(LeetCodeProgressController.class)
                        .recentSubmissions(username, DEFAULT_RECENT_SUBMISSIONS)).withRel("recent-submissions"));
    }

    /**
     * {@code CollectionModel}, not {@code PagedModel}: LeetCode's API takes only a limit, with no
     * offset or total count to page against, unlike {@code GET /api/history/me} which is backed
     * by a real database query and genuinely paginated. {@code limit} is clamped server-side
     * regardless of what the caller asks for.
     */
    @GetMapping("/{username}/recent-submissions")
    public CollectionModel<RecentSubmissionDto> recentSubmissions(
            @PathVariable String username,
            @RequestParam(defaultValue = "" + DEFAULT_RECENT_SUBMISSIONS) int limit) {
        var submissions = leetCodeProgressService.recentSubmissionsFor(username, limit);
        return CollectionModel.of(submissions,
                linkTo(methodOn(LeetCodeProgressController.class).recentSubmissions(username, limit)).withSelfRel(),
                linkTo(methodOn(LeetCodeProgressController.class).progress(username)).withRel("progress"));
    }
}
