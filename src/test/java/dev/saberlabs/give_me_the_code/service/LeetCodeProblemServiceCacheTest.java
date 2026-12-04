package dev.saberlabs.give_me_the_code.service;

import dev.saberlabs.give_me_the_code.client.LeetCodeClient;
import dev.saberlabs.give_me_the_code.client.LeetCodeProblemPage;
import dev.saberlabs.give_me_the_code.model.Difficulty;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Same reasoning as {@link LeetCodeProgressServiceCacheTest}: {@code @Cacheable} needs the real AOP proxy. */
class LeetCodeProblemServiceCacheTest {

    @Configuration
    @EnableCaching
    static class CacheTestConfig {
        @Bean
        LeetCodeClient leetCodeClient() {
            return mock(LeetCodeClient.class);
        }

        @Bean
        LeetCodeProblemService leetCodeProblemService(LeetCodeClient leetCodeClient) {
            return new LeetCodeProblemService(leetCodeClient);
        }

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("leetCodeProblems");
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
    void repeatedCallsWithTheSameFilterAndPageHitLeetCodeOnlyOnce() {
        context = new AnnotationConfigApplicationContext(CacheTestConfig.class);
        LeetCodeClient leetCodeClient = context.getBean(LeetCodeClient.class);
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(996, List.of()));
        LeetCodeProblemService service = context.getBean(LeetCodeProblemService.class);

        service.listProblems(Difficulty.HARD, null, null, null, PageRequest.of(0, 20));
        service.listProblems(Difficulty.HARD, null, null, null, PageRequest.of(0, 20));

        verify(leetCodeClient, times(1)).fetchProblems(any(), anyInt(), anyInt());
    }

    @Test
    void aDifferentPageIsCachedSeparately() {
        context = new AnnotationConfigApplicationContext(CacheTestConfig.class);
        LeetCodeClient leetCodeClient = context.getBean(LeetCodeClient.class);
        when(leetCodeClient.fetchProblems(any(), anyInt(), anyInt())).thenReturn(new LeetCodeProblemPage(996, List.of()));
        LeetCodeProblemService service = context.getBean(LeetCodeProblemService.class);

        service.listProblems(Difficulty.HARD, null, null, null, PageRequest.of(0, 20));
        service.listProblems(Difficulty.HARD, null, null, null, PageRequest.of(1, 20));

        verify(leetCodeClient, times(2)).fetchProblems(any(), anyInt(), anyInt());
    }
}
