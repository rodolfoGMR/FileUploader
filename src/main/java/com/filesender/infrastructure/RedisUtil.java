package com.filesender.infrastructure;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * Utility class for interacting with Redis.
 *
 * <p>Provides simple get/set/delete operations with optional TTL support.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisUtil {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String KEY_PREFIX = "file-uploader:";

    /**
     * Stores a value in Redis with no expiration.
     *
     * @param key   the cache key (will be prefixed)
     * @param value the value to store
     */
    public void set(String key, String value) {
        String prefixedKey = KEY_PREFIX + key;
        log.debug("Redis SET [{}] = {}", prefixedKey, value);
        redisTemplate.opsForValue().set(prefixedKey, value);
    }

    /**
     * Stores a value in Redis with a TTL.
     *
     * @param key     the cache key (will be prefixed)
     * @param value   the value to store
     * @param timeout the time-to-live duration
     */
    public void set(String key, String value, Duration timeout) {
        String prefixedKey = KEY_PREFIX + key;
        log.debug("Redis SET [{}] = {} (TTL={})", prefixedKey, value, timeout);
        redisTemplate.opsForValue().set(prefixedKey, value, timeout);
    }

    /**
     * Retrieves a value from Redis.
     *
     * @param key the cache key (will be prefixed)
     * @return an Optional containing the value, or empty if not found
     */
    public Optional<String> get(String key) {
        String prefixedKey = KEY_PREFIX + key;
        String value = redisTemplate.opsForValue().get(prefixedKey);
        log.debug("Redis GET [{}] = {}", prefixedKey, value);
        return Optional.ofNullable(value);
    }

    /**
     * Deletes a key from Redis.
     *
     * @param key the cache key (will be prefixed)
     * @return true if the key was deleted, false if it did not exist
     */
    public Boolean delete(String key) {
        String prefixedKey = KEY_PREFIX + key;
        log.debug("Redis DEL [{}]", prefixedKey);
        return redisTemplate.delete(prefixedKey);
    }

    /**
     * Checks if a key exists in Redis.
     *
     * @param key the cache key (will be prefixed)
     * @return true if the key exists
     */
    public Boolean exists(String key) {
        String prefixedKey = KEY_PREFIX + key;
        return Boolean.TRUE.equals(redisTemplate.hasKey(prefixedKey));
    }
}
