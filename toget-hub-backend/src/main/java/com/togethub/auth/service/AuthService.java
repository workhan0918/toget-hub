package com.togethub.auth.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.dto.request.LoginRequest;
import com.togethub.auth.dto.request.RefreshRequest;
import com.togethub.auth.dto.request.SignupRequest;
import com.togethub.auth.dto.response.LoginResponse;
import com.togethub.auth.dto.response.RefreshResponse;
import com.togethub.auth.dto.response.SignupResponse;
import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.auth.repository.RedisTokenStore;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.exception.CustomException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RedisTokenStore redisTokenStore;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    // AUTH-01
    @Transactional
    public SignupResponse signup(SignupRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new CustomException(HttpStatus.CONFLICT, "이미 가입된 이메일입니다.");
        }

        User user = new User(
                request.email(),
                passwordEncoder.encode(request.password()),
                request.name(),
                request.nickname(),
                request.phone()
        );
        User saved = userRepository.save(user);

        return new SignupResponse(
                saved.getId(),
                saved.getEmail(),
                saved.getName(),
                saved.getNickname(),
                saved.getPhone()
        );
    }

    // AUTH-02
    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new CustomException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new CustomException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다.");
        }

        String accessToken = jwtTokenProvider.createAccessToken(user.getEmail());
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getEmail());

        String tokenHash = hashToken(refreshToken);

        redisTokenStore.save(
                user.getEmail(),
                tokenHash,
                jwtTokenProvider.getRemainingValidity(refreshToken)
        );

        return new LoginResponse(accessToken, refreshToken);
    }

    // AUTH-03
    public void logout(String requesterEmail) {
        redisTokenStore.delete(requesterEmail);
    }

    // AUTH-04
    public RefreshResponse refresh(RefreshRequest request) {
        String refreshToken = request.refreshToken();


        // 1. 서명, 만료, 토큰 종류 검사
        if (!jwtTokenProvider.validateRefreshToken(refreshToken)) {
            throw new CustomException(
                    HttpStatus.UNAUTHORIZED,
                    "리프레시 토큰이 유효하지 않습니다."
            );
        }

        String email = jwtTokenProvider.getEmail(refreshToken);

        // 2. 현재 저장된 해시 확인
        String savedHash = redisTokenStore.findHash(email)
                .orElseThrow(() -> new CustomException(
                        HttpStatus.UNAUTHORIZED,
                        "폐기된 리프레시 토큰입니다."
                ));

        String currentHash = hashToken(refreshToken);

        if (!savedHash.equals(currentHash)) {
            throw new CustomException(
                    HttpStatus.UNAUTHORIZED,
                    "폐기된 리프레시 토큰입니다."
            );
        }

        // 3. 새 토큰 두 개 생성
        String newAccessToken =
                jwtTokenProvider.createAccessToken(email);

        String newRefreshToken =
                jwtTokenProvider.createRefreshToken(email);

        // 4. 현재 해시가 여전히 일치할 때만 교체
        boolean rotated = redisTokenStore.rotate(
                email,
                currentHash,
                hashToken(newRefreshToken),
                jwtTokenProvider.getRemainingValidity(newRefreshToken)
        );

        if (!rotated) {
            throw new CustomException(
                    HttpStatus.UNAUTHORIZED,
                    "이미 사용되었거나 폐기된 리프레시 토큰입니다."
            );
        }

        // 5. 교체에 성공한 경우에만 클라이언트에 반환
        return new RefreshResponse(
                newAccessToken,
                newRefreshToken
        );
    }

    private String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 알고리즘을 사용할 수 없습니다.", e);
        }
    }
}
