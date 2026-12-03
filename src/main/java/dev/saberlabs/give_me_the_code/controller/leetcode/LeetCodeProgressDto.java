package dev.saberlabs.give_me_the_code.controller.leetcode;

public record LeetCodeProgressDto(String leetcodeUsername, int easySolved, int mediumSolved, int hardSolved,
                                   int totalSolved) {
}
