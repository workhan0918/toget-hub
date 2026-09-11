package com.togethub.auth.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

public class JwtAuthenticationFilter extends OncePerRequestFilter { // 스프링이 제공하는 기본 클래스, 요청 하나당 딱 한번만 실행됨

    private final JwtTokenProvider jwtTokenProvider;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        // 프론트에서 보낸 요청의 Authorization 헤더를 꺼내봄
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            // 토큰 유효성 검사 후 로그인 상태 Spring Security에 등록
            if (jwtTokenProvider.validateAccessToken(token)) {
                String email = jwtTokenProvider.getEmail(token);
                var authentication = new UsernamePasswordAuthenticationToken(email, null, List.of()); // email, 비밀번호, 권한목록
                SecurityContextHolder.getContext().setAuthentication(authentication); // SecurityContextHolder는 SpringSecurity가 지금 이 요청을 누가 보냈는지 저장해두는 곳
            }
        }

        filterChain.doFilter(request, response);
    }
}
