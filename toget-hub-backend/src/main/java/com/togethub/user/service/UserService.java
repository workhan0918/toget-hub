package com.togethub.user.service;

import com.togethub.auth.domain.User;
import com.togethub.auth.repository.UserRepository;
import com.togethub.common.exception.CustomException;
import com.togethub.user.dto.request.UserUpdateRequest;
import com.togethub.user.dto.response.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    // USER-01: 내 정보 조회
    public UserResponse getMe(String email) {
        User user = findByEmailOrThrow(email);
        return UserResponse.from(user);
    }

    // USER-01: 내 정보 수정
    @Transactional
    public UserResponse updateMe(String email, UserUpdateRequest request) {
        User user = findByEmailOrThrow(email);
        user.update(request.name(), request.nickname(), request.phone());
        return UserResponse.from(user);
    }

    private User findByEmailOrThrow(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new CustomException(HttpStatus.NOT_FOUND, "해당 유저를 찾을 수 없습니다."));
    }
}
