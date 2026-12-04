package dev.saberlabs.give_me_the_code.controller.leetcode;

import dev.saberlabs.give_me_the_code.model.Difficulty;
import dev.saberlabs.give_me_the_code.service.LeetCodeProblemService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.hateoas.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * LeetCode's own public problem catalog ({@code leetcode.com/problemset/all}), not limited to
 * challenges this app has cached as a daily {@code Challenge} — browsing it doesn't require
 * having attempted anything, so there is nothing per-item to link to in this app's own API.
 *
 * <p>Sorting reuses Spring Data's own {@code ?sort=} query param (e.g. {@code ?sort=acRate,desc})
 * instead of inventing a custom one: {@code Pageable} already parses it into {@code getSort()},
 * which {@code LeetCodeProblemService} maps onto LeetCode's {@code orderBy}/{@code sortOrder}.
 * Supported sort properties: {@code frontendQuestionId}, {@code acRate}, {@code difficulty},
 * {@code frequency}, {@code solutionCount}.
 */
@Tag(name = "LeetCode Problems", description = "LeetCode's public problem catalog: filter, search, and sort")
@RestController
@RequestMapping("/api/leetcode/problems")
public class LeetCodeProblemController {

    private final LeetCodeProblemService leetCodeProblemService;

    public LeetCodeProblemController(LeetCodeProblemService leetCodeProblemService) {
        this.leetCodeProblemService = leetCodeProblemService;
    }

    @GetMapping
    public PagedModel<ProblemDto> problems(
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean paidOnly,
            @PageableDefault(size = 20) Pageable pageable) {
        Page<ProblemDto> page = leetCodeProblemService.listProblems(difficulty, tags, search, paidOnly, pageable);
        var metadata = new PagedModel.PageMetadata(
                page.getSize(), page.getNumber(), page.getTotalElements(), page.getTotalPages());
        return PagedModel.of(page.getContent(), metadata);
    }
}
