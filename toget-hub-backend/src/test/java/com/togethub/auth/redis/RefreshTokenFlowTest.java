package com.togethub.auth.redis;

import com.togethub.auth.domain.User;
import com.togethub.auth.dto.request.LoginRequest;
import com.togethub.auth.dto.request.RefreshRequest;
import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.auth.repository.RedisTokenStore;
import com.togethub.auth.repository.UserRepository;
import com.togethub.auth.service.AuthService;
import com.togethub.common.exception.CustomException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.togethub.auth.dto.response.RefreshResponse;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DataRedisTest(properties = {
        "spring.data.redis.host=localhost",
        "spring.data.redis.port=6379",
        "jwt.secret=redis-flow-test-secret-key-at-least-32-bytes",
        "jwt.access-token-validity-ms=60000",
        "jwt.refresh-token-validity-ms=120000"
})
@Import({
        RedisTokenStore.class,
        JwtTokenProvider.class
})
@EnabledIfEnvironmentVariable(
        named = "RUN_REDIS_TEST",
        matches = "true"
)
public class RefreshTokenFlowTest {

    @Autowired
    RedisTokenStore tokenStore;

    @Autowired
    JwtTokenProvider jwtTokenProvider;

    private AuthService authService;

    private final String email =
            UUID.randomUUID() + "@example.com";

    @BeforeEach
    void setUp() {
        UserRepository userRepository =
                mock(UserRepository.class);

        PasswordEncoder passwordEncoder =
                mock(PasswordEncoder.class);

        User user = mock(User.class);
        when(user.getEmail()).thenReturn(email);
        when(user.getPassword()).thenReturn("stored-test-hash");

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "test-password", "stored-test-hash"
        )).thenReturn(true);

        authService = new AuthService(
                userRepository,
                tokenStore,
                passwordEncoder,
                jwtTokenProvider
        );
    }

    @AfterEach
    void cleanUp() {
        tokenStore.delete(email);
    }

    @Test
    void rotatesTokensAndRejectReuseAndLogout() {
        // 1. 로그인: 실제 JWT 생성과 Redis 저장
        var login = authService.login(
                new LoginRequest(email, "test-password")
        );

        String tokenA = login.refreshToken();

        // 로그인에서 받은 Refresh
        assertTrue(jwtTokenProvider.validateRefreshToken(tokenA));

        assertTrue(tokenStore.findHash(email).isPresent());

        // 2. A로 갱신: 새로운 B 반환
        var firstRefresh = authService.refresh(
                new RefreshRequest(tokenA)
        );

        String tokenB = firstRefresh.refreshToken();

        assertNotEquals(tokenA, tokenB);
        // 갱신에서 받은 Access
        assertTrue(jwtTokenProvider.validateAccessToken(
                firstRefresh.accessToken()
        ));
        assertTrue(jwtTokenProvider.validateRefreshToken(tokenB));

        // 3. 이미 사용한 A는 재사용 불가
        CustomException reuseError = assertThrows(
                CustomException.class,
                () -> authService.refresh(
                        new RefreshRequest(tokenA)
                )
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                reuseError.getStatus()
        );

        // 4. A 재사용이 거부돼도 정상 토큰 B는 사용 가능
        var secondRefresh = authService.refresh(
                new RefreshRequest(tokenB)
        );

        String tokenC = secondRefresh.refreshToken();

        assertNotEquals(tokenB, tokenC);
        assertTrue(jwtTokenProvider.validateRefreshToken(tokenC));

        // 5. 로그아웃: Redis 저장 정보 삭제
        authService.logout(email);

        assertTrue(tokenStore.findHash(email).isEmpty());

        // 6. 로그아웃 후 C로 갱신해도 거부
        CustomException logoutError = assertThrows(
                CustomException.class,
                () -> authService.refresh(
                        new RefreshRequest(tokenC)
                )
        );

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                logoutError.getStatus()
        );
    }

    @Test
    void onlyOneConcurrentRefreshSucceeds() throws Exception {
        var login = authService.login(
                new LoginRequest(email, "test-password")
        );

        String originalToken = login.refreshToken();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Callable<RefreshResponse> attempt = () -> {
                ready.countDown();

                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalArgumentException(
                            "동시 실행 시작 신호를 받지 못했습니다."
                    );
                }
                try {
                    return authService.refresh(
                            new RefreshRequest(originalToken)
                    );
                } catch (CustomException exception) {
                    assertEquals(
                            HttpStatus.UNAUTHORIZED,
                            exception.getStatus()
                    );

                    // 정상적으로 거부된 요청
                    return null;
                }
            };

            Future<RefreshResponse> first =
                    executor.submit(attempt);

            Future<RefreshResponse> second =
                    executor.submit(attempt);

            assertTrue(
                    ready.await(5, TimeUnit.SECONDS),
                    "두 요청이 실행 준비를 마쳐야 합니다."
            );

            // 준비된 두 요청을 함께 출발시킴
            start.countDown();

            RefreshResponse firstResult =
                    first.get(10, TimeUnit.SECONDS);

            RefreshResponse secondResult =
                    second.get(10, TimeUnit.SECONDS);

            int successCount =
                    (firstResult != null ? 1 : 0)
                    + (secondResult != null ? 1 : 0);

            assertEquals(1, successCount);

            RefreshResponse winner =
                    firstResult != null
                            ? firstResult
                            : secondResult;

            assertNotNull(winner);

            // 실패한 요청이 정상 토큰을 지우지 않았는지 확인
            var nextRefresh = authService.refresh(
                    new RefreshRequest(winner.refreshToken())
            );

            assertTrue(jwtTokenProvider.validateRefreshToken(
                    nextRefresh.refreshToken()
            ));
        } finally {
            // 중간에 실패해도 대기 중인 작업을 풀고 정리
            start.countDown();
            executor.shutdownNow();

            assertTrue(executor.awaitTermination(
                    5, TimeUnit.SECONDS
            ));
        }
    }
}
