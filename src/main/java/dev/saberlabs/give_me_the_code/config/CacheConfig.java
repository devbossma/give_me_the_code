package dev.saberlabs.give_me_the_code.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Enables {@code @Cacheable} for the LeetCode-passthrough services. The cache manager itself is
 * Spring Boot's own auto-configured {@code CaffeineCacheManager} (Caffeine is on the classpath,
 * cache names and the expiry/size spec are set in {@code application.properties}), not a
 * hand-built bean here: letting Boot's auto-configuration do it is the point.
 */
@Configuration
@EnableCaching
public class CacheConfig {
}
