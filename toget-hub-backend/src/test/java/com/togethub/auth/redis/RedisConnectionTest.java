package com.togethub.auth.redis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;

@EnabledIfEnvironmentVariable(
        named = "RUN_REDIS_TEST",
        matches = "true"
)
public class RedisConnectionTest {

    @Test
    void connectsToRedis() {
        LettuceConnectionFactory factory =
                new LettuceConnectionFactory("localhost", 6379);

        try {
            factory.afterPropertiesSet();

            try (RedisConnection connection = factory.getConnection()) {
                assertEquals("PONG", connection.ping());
            }
        } finally {
            factory.destroy();
        }
    }
}
