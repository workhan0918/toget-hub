package com.togethub.auth.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.dto.request.LoginRequest;
import com.togethub.auth.dto.request.RefreshRequest;
import com.togethub.auth.dto.request.SignupRequest;
import com.togethub.auth.dto.response.LoginResponse;
import com.togethub.auth.dto.response.RefreshResponse;
import com.togethub.auth.dto.response.SignupResponse;
import com.togethub.auth.jwt.JwtTokenProvider;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.exception.CustomException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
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
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new CustomException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new CustomException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다.");
        }

        String accessToken = jwtTokenProvider.createAccessToken(user.getEmail());
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getEmail());

        return new LoginResponse(accessToken, refreshToken);
    }

    // AUTH-04
    public RefreshResponse refresh(RefreshRequest request) {
        if (!jwtTokenProvider.validateToken(request.refreshToken())) {
            throw new CustomException(HttpStatus.UNAUTHORIZED, "리프레시 토큰이 유효하지 않습니다.");
        }

        String email = jwtTokenProvider.getEmail(request.refreshToken());
        String newAccessToken = jwtTokenProvider.createAccessToken(email);

        return new RefreshResponse(newAccessToken);
    }
}
