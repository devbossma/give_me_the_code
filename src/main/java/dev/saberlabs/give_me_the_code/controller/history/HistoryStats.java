package dev.saberlabs.give_me_the_code.controller.history;

/** Aggregate counts across every attempt the caller has recorded; returned by {@code GET /api/history/me/stats}. */
public record HistoryStats(long attempted, long succeeded, long failed) {
}
