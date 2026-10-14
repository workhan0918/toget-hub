package com.togethub.auth.domain;

import com.togethub.common.domain.BaseTimeEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    // BCrypt로 암호화(해쉬)된 값만 저장, 本 비밀번호 절대 여기 넣지 말것
    @Column(name = "password_hash", nullable = false)
    private String password;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "nick_name", length = 100)
    private String nickname;

    @Column(nullable = false, length = 20)
    private String phone;

    public User(String email, String encodedPassword, String name, String nickname, String phone) {
        this.email = email;
        this.password = encodedPassword;
        this.name = name;
        this.nickname = nickname;
        this.phone = phone;
    }

    // USER-01: 내 정보 수정 (더티 체킹)
    public void update(String name, String nickname, String phone) {
        this.name = name;
        this.nickname = nickname;
        this.phone = phone;
    }
}
