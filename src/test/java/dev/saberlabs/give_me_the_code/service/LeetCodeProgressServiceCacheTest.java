package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeDifficultyCount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code @Cacheable} only does anything through Spring's AOP proxy, so this needs a real (if
 * minimal) application context, the same reason {@code LeetCodeGraphQlClientRetryTest} doesn't
 * use plain {@code new ...(...)} for {@code @Retryable}.
 */
class LeetCodeProgressServiceCacheTest {

    @Configuration
    @EnableCaching
    static class CacheTestConfig {
        @Bean
        LeetCodeClient leetCodeClient() {
            return mock(LeetCodeClient.class);
        }

        @Bean
        LeetCodeProgressService leetCodeProgressService(LeetCodeClient leetCodeClient) {
            return new LeetCodeProgressService(leetCodeClient);
        }

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("leetCodeProgress", "leetCodeRecentSubmissions");
        }
    }

    private AnnotationConfigApplicationContext context;

    @AfterEach
    void cleanUp() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void repeatedCallsForTheSameUsernameHitLeetCodeOnlyOnce() {
        context = new AnnotationConfigApplicationContext(CacheTestConfig.class);
        LeetCodeClient leetCodeClient = context.getBean(LeetCodeClient.class);
        when(leetCodeClient.fetchSolvedCounts("real-user")).thenReturn(List.of(
                new LeetCodeDifficultyCount("All", 42), new LeetCodeDifficultyCount("Easy", 20)));
        LeetCodeProgressService service = context.getBean(LeetCodeProgressService.class);

        var first = service.progressFor("real-user");
        var second = service.progressFor("real-user");

        assertThat(first).isEqualTo(second);
        verify(leetCodeClient, times(1)).fetchSolvedCounts("real-user");
    }

    @Test
    void differentUsernamesAreCachedSeparately() {
        context = new AnnotationConfigApplicationContext(CacheTestConfig.class);
        LeetCodeClient leetCodeClient = context.getBean(LeetCodeClient.class);
        when(leetCodeClient.fetchSolvedCounts("alice")).thenReturn(List.of(new LeetCodeDifficultyCount("All", 10)));
        when(leetCodeClient.fetchSolvedCounts("bob")).thenReturn(List.of(new LeetCodeDifficultyCount("All", 20)));
        LeetCodeProgressService service = context.getBean(LeetCodeProgressService.class);

        service.progressFor("alice");
        service.progressFor("bob");

        verify(leetCodeClient, times(1)).fetchSolvedCounts("alice");
        verify(leetCodeClient, times(1)).fetchSolvedCounts("bob");
    }

    @Test
    void recentSubmissionsAreCachedPerUsernameAndLimit() {
        context = new AnnotationConfigApplicationContext(CacheTestConfig.class);
        LeetCodeClient leetCodeClient = context.getBean(LeetCodeClient.class);
        when(leetCodeClient.fetchRecentAcSubmissions("real-user", 20)).thenReturn(List.of());
        LeetCodeProgressService service = context.getBean(LeetCodeProgressService.class);

        service.recentSubmissionsFor("real-user", 20);
        service.recentSubmissionsFor("real-user", 20);

        verify(leetCodeClient, times(1)).fetchRecentAcSubmissions("real-user", 20);
    }
}
