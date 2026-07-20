package com.togethub.common.controller;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Neon DB 연결 테스트용 임시 엔드포인트.
 * GET /api/v1/health/db 호출 시 "SELECT 1"을 날려서 연결이 살아있는지만 확인.
 */
@RestController
public class HealthController {

    @PersistenceContext
    private EntityManager entityManager;

    @GetMapping("/api/v1/health/db")
    public Map<String, Object> checkDbConnection() {
        Object result = entityManager.createNativeQuery("SELECT 1").getSingleResult();
        return Map.of(
                "status", "UP",
                "result", result
        );
    }
}