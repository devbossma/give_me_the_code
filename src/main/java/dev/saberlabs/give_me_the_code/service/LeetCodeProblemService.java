package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemPage;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemSummary;
import dev.saberlabs.give_me_the_code.controller.leetcode.ProblemDto;
import dev.saberlabs.give_me_the_code.model.Difficulty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * LeetCode's public problem catalog, filterable by difficulty. Unlike the recent-submissions
 * lookup, {@code questionList} reports a real total count, so this is backed by a genuine
 * {@code Page}, not a bounded, un-paged list.
 */
@Service
public class LeetCodeProblemService {

    /** A defensive cap, same spirit as {@link LeetCodeProgressService}'s: LeetCode is the real limit either way. */
    private static final int MAX_PAGE_SIZE = 100;

    private final LeetCodeClient leetCodeClient;

    public LeetCodeProblemService(LeetCodeClient leetCodeClient) {
        this.leetCodeClient = leetCodeClient;
    }

    public Page<ProblemDto> listProblems(Difficulty difficulty, Pageable pageable) {
        int limit = Math.min(pageable.getPageSize(), MAX_PAGE_SIZE);
        int skip = (int) pageable.getOffset();
        String difficultyParam = difficulty == null ? null : difficulty.name();

        LeetCodeProblemPage raw = leetCodeClient.fetchProblems(difficultyParam, skip, limit);
        List<ProblemDto> content = raw.data().stream().map(LeetCodeProblemService::toDto).toList();
        return new PageImpl<>(content, pageable, raw.totalNum());
    }

    private static ProblemDto toDto(LeetCodeProblemSummary raw) {
        Difficulty difficulty = Difficulty.valueOf(raw.difficulty().toUpperCase(Locale.ROOT));
        return new ProblemDto(raw.frontendQuestionId(), raw.title(), raw.titleSlug(), difficulty, raw.paidOnly());
    }
}
