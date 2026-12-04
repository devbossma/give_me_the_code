package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemFilter;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemPage;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemSummary;
import dev.saberlabs.give_me_the_code.controller.leetcode.ProblemDto;
import dev.saberlabs.give_me_the_code.model.Difficulty;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * LeetCode's public problem catalog, filterable by difficulty/tags/free-text/premium status and
 * sortable. Unlike the recent-submissions lookup, {@code questionList} reports a real total
 * count, so this is backed by a genuine {@code Page}, not a bounded, un-paged list.
 */
@Service
public class LeetCodeProblemService {

    /** A defensive cap, same spirit as {@link LeetCodeProgressService}'s: LeetCode is the real limit either way. */
    private static final int MAX_PAGE_SIZE = 100;

    /**
     * Our own sortable property names (what a {@code ?sort=} query param would name) mapped to
     * LeetCode's {@code QuestionOrderByEnum} values, confirmed live since LeetCode's schema
     * introspection is disabled. A sort property with no entry here is silently ignored rather
     * than rejected: this is a browse endpoint, and falling back to LeetCode's default ordering
     * is a reasonable degradation, not a mistake worth failing the whole request over.
     */
    private static final Map<String, String> SORT_PROPERTY_TO_ORDER_BY = Map.of(
            "frontendQuestionId", "FRONTEND_ID",
            "acRate", "AC_RATE",
            "difficulty", "DIFFICULTY",
            "frequency", "FREQUENCY",
            "solutionCount", "SOLUTION_NUM");

    private final LeetCodeClient leetCodeClient;

    public LeetCodeProblemService(LeetCodeClient leetCodeClient) {
        this.leetCodeClient = leetCodeClient;
    }

    /** Cached: the catalog itself barely changes minute to minute, unlike a user's own activity. */
    @Cacheable(cacheNames = "leetCodeProblems",
            key = "#difficulty + ':' + #tags + ':' + #search + ':' + #paidOnly + ':' + #pageable")
    public Page<ProblemDto> listProblems(Difficulty difficulty, List<String> tags, String search,
                                          Boolean paidOnly, Pageable pageable) {
        int limit = Math.min(pageable.getPageSize(), MAX_PAGE_SIZE);
        int skip = (int) pageable.getOffset();

        LeetCodeProblemFilter filter = toLeetCodeFilter(difficulty, tags, search, paidOnly, pageable.getSort());
        LeetCodeProblemPage raw = leetCodeClient.fetchProblems(filter, skip, limit);
        List<ProblemDto> content = raw.data().stream().map(LeetCodeProblemService::toDto).toList();
        return new PageImpl<>(content, pageable, raw.totalNum());
    }

    private static LeetCodeProblemFilter toLeetCodeFilter(Difficulty difficulty, List<String> tags, String search,
                                                            Boolean paidOnly, Sort sort) {
        String difficultyParam = difficulty == null ? null : difficulty.name();
        String orderBy = null;
        String sortOrder = null;

        Sort.Order order = sort.stream().findFirst().orElse(null);
        if (order != null) {
            orderBy = SORT_PROPERTY_TO_ORDER_BY.get(order.getProperty());
            if (orderBy != null) {
                sortOrder = order.isAscending() ? "ASCENDING" : "DESCENDING";
            }
        }
        return new LeetCodeProblemFilter(difficultyParam, tags, search, paidOnly, orderBy, sortOrder);
    }

    private static ProblemDto toDto(LeetCodeProblemSummary raw) {
        Difficulty difficulty = Difficulty.valueOf(raw.difficulty().toUpperCase(Locale.ROOT));
        return new ProblemDto(raw.frontendQuestionId(), raw.title(), raw.titleSlug(), difficulty, raw.paidOnly());
    }
}
