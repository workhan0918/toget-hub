package com.togethub.auth.redis;

import com.togethub.auth.repository.RedisTokenStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataRedisTest(properties = {
        "spring.data.redis.host=localhost",
        "spring.data.redis.port=6379"
})
@Import(RedisTokenStore.class)
@EnabledIfEnvironmentVariable(
        named = "RUN_REDIS_TEST",
        matches = "true"
)
public class RedisTokenStoreTest {

    @Autowired
    RedisTokenStore tokenStore;

    @Autowired
    StringRedisTemplate redisTemplate;

    private final String email =
            UUID.randomUUID() + "@example.com";

    @AfterEach
    void cleanUp() {
        tokenStore.delete(email);
    }

    @Test
    void savesHashWithTtl() {
        tokenStore.save(
                email,
                "sample-hash",
                Duration.ofSeconds(30)
        );

        assertEquals(
                "sample-hash",
                tokenStore.findHash(email).orElseThrow()
        );

        Long ttl = redisTemplate.getExpire(
                "auth:refresh:" + email
        );

        assertNotNull(ttl);
        assertTrue(ttl > 0 && ttl <= 30);
    }

    @Test
    void deletesSavedHash() {
        tokenStore.save(
                email,
                "sample-hash",
                Duration.ofSeconds(30)
        );

        tokenStore.delete(email);

        assertTrue(tokenStore.findHash(email).isEmpty());
    }

    @Test
    void rotatestHashAndRejectsPreviousHash() {
        tokenStore.save(
                email, "old-hash", Duration.ofSeconds(30)
        );

        boolean firstResult = tokenStore.rotate(
                email,
                "old-hash",
                "new-hash",
                Duration.ofSeconds(30)
        );

        boolean secondResult = tokenStore.rotate(
                email,
                "old-hash",
                "another-hash",
                Duration.ofSeconds(30)
        );

        assertTrue(firstResult);
        assertFalse(secondResult);
        assertEquals(
                "new-hash",
                tokenStore.findHash(email).orElseThrow()
        );
    }

    @Test
    void rejectsRotationWithWrongHash() {
        tokenStore.save(
                email, "valid-hash", Duration.ofSeconds(30)
        );

        boolean result = tokenStore.rotate(
                email,
                "wrong-hash",
                "new-hash",
                Duration.ofSeconds(30)
        );

        assertFalse(result);
        assertEquals(
                "valid-hash",
                tokenStore.findHash(email).orElseThrow()
        );
    }

    @Test
    void rejectRotationWhenKeyDoesNotExist() {
        boolean result = tokenStore.rotate(
                email,
                "old-hash",
                "new-hash",
                Duration.ofSeconds(30)
        );

        assertFalse(result);
        assertTrue(tokenStore.findHash(email).isEmpty());
    }
}
