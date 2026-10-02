package com.togethub.auth.repository;

import com.togethub.auth.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByUserId(Long userId);

    Optional<RefreshToken> findByUserEmail(String email);

    @Modifying
    @Query("delete from RefreshToken rt where rt.user.email = :email")
    int deleteByUserEmail(@Param("email") String email);
}
