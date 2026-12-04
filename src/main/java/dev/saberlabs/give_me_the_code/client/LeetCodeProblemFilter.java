package dev.saberlabs.give_me_the_code.client;

import java.util.List;

/**
 * Every filter/sort LeetCode's public {@code questionList} query accepts, confirmed live against
 * the real endpoint (introspection is disabled there, so this was found by probing): difficulty,
 * topic tags, a free-text search, a premium-only flag, and a sort ({@code orderBy} is
 * {@code QuestionOrderByEnum} — confirmed values include {@code FRONTEND_ID}, {@code AC_RATE},
 * {@code DIFFICULTY}, {@code FREQUENCY}, {@code SOLUTION_NUM}; {@code sortOrder} is
 * {@code ASCENDING}/{@code DESCENDING}). Any field left {@code null}/empty is simply omitted from
 * the request. One LeetCode quirk worth knowing: {@code premiumOnly: false} behaves the same as
 * omitting it — LeetCode does not use it to mean "free problems only", only "premium problems only"
 * when {@code true}.
 */
public record LeetCodeProblemFilter(String difficulty, List<String> tags, String searchKeywords,
                                     Boolean premiumOnly, String orderBy, String sortOrder) {

    public static final LeetCodeProblemFilter NONE =
            new LeetCodeProblemFilter(null, null, null, null, null, null);
}
