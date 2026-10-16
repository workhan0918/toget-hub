package com.togethub.auth.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class RedisTokenStore {

    private static final String KEY_PREFIX = "auth:refresh:";

    private final StringRedisTemplate redisTemplate;

    public void save(
            String email,
            String tokenHash,
            Duration remainingLifeTime
    ) {
        if (remainingLifeTime.isZero() || remainingLifeTime.isNegative()) {
            throw new IllegalStateException(
                    "토큰의 남은 유효 시간은 양수여야 합니다."
            );
        }

        redisTemplate.opsForValue().set(
                KEY_PREFIX + email,
                tokenHash,
                remainingLifeTime
        );
    }

    public Optional<String> findHash(String email) {
        return Optional.ofNullable(
                redisTemplate.opsForValue().get(KEY_PREFIX + email)
        );
    }

    public void delete(String email) {
        redisTemplate.delete(KEY_PREFIX + email);
    }

    private static final DefaultRedisScript<Long> ROTATE_SCRIPT =
            new DefaultRedisScript<>("""
                local current = redis.call('GET', KEYS[1])
              
                if not current or current ~= ARGV[1] then
                    return 0
                end
             
                redis.call(
                    'SET', KEYS[1], ARGV[2], 'PX', ARGV[3]
                )
             
                return 1
              """, Long.class);

    public boolean rotate (
            String email,
            String expectedHash,
            String newHash,
            Duration remainingLifeTime
    ) {
        long ttlMillis = remainingLifeTime.toMillis();

        if (ttlMillis <= 0) {
            throw new IllegalStateException(
                    "토큰의 남은 유효 시간은 1밀리초 이상이어야 합니다."
            );
        }

        if (expectedHash.equals(newHash)) {
            throw new IllegalArgumentException(
                "새 토큰의 해시는 기존 해시와 달라야 합니다."
            );
        }

        Long result = redisTemplate.execute(
                ROTATE_SCRIPT,
                List.of(KEY_PREFIX + email),
                expectedHash,
                newHash,
                Long.toString(ttlMillis)
        );

        return Long.valueOf(1L).equals(result);
    }
}
