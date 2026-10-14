# PostgreSQL 초기 구성

대상: PostgreSQL 16, 새 `togethub` 데이터베이스. 기존 데이터베이스의 변경용 마이그레이션이 아니다.

## 적용 순서

1. DB 소유자 `togethub_admin`으로 `togethub`에 접속한다.
2. 서비스 로그인 역할 `togethub_app`을 생성하고 `\password togethub_app`으로 암호를 설정한다.
3. `001-init-schema.sql`을 적용한다.
4. `002-app-permissions.sql`을 적용한다.
5. 서비스 계정으로 접속하고 Spring Boot의 `prod` 프로필 (`ddl-auto: validate`)로 검증한다.

```text
psql "host=RDS_ENDPOINT port=5432 dbname=togethub user=togethub_admin sslmode=verify-full sslrootcert=/home/ubuntu/.postgresql/rds-ca.pem" -W -v ON_ERROR_STOP=1 -f /home/ubuntu/001-init-schema.sql
psql "host=RDS_ENDPOINT port=5432 dbname=togethub user=togethub_admin sslmode=verify-full sslrootcert=/home/ubuntu/.postgresql/rds-ca.pem" -W -v ON_ERROR_STOP=1 -f /home/ubuntu/002-app-permissions.sql
```

각 파일은 트랜잭션으로 적용된다. 기존 테이블은 삭제하거나 덮어쓰지 않으며, 초기 파일 재실행은 오류로 중단된다. 오류 발생 시 psql 세션 종료로 미완료 트랜잭션이 롤백된다. `IF NOT EXISTS`로 다른 구조를 숨기지 않는다.

테이블은 관리자가 소유한다. 서비스 계정에는 데이터 변경과 ID 시퀀스 사용 권한만 부여한다. 이후 테이블 추가 시 해당 테이블/시퀀스의 권한도 적용해야 한다. DB 암호와 JWT 비밀키는 저장소에 넣지 않는다.

## 코드 및 문서 대조

- Entity 11개와 `task_labels` 연결 테이블을 포함해 총 12개 테이블이다.
- ERD에 빠져 있는 `refresh_tokens`는 실제 Entity 기준으로 포함했다.
- `users.phone`은 코드 및 상세 정의의 20자 기준이다. ERD 관계도에는 100자로 기재되어 있어 정리가 필요하다.
- 멤버의 `role`은 Entity의 기본 길이 255자에 맞췄다. 문서는 20자이므로 향후 계약을 통일해야 한다.
- 날짜 값은 JPA Auditing / Entity 생명주기 콜백이 채운다. 문서 일부의 `now()` 기본값은 추가하지 않았다.
- `tasks`의 ID 필드는 Java에서 Long이지만 문서상 FK를 명시했다. 기본 삭제 정책은 NO ACTION이며 DB CASCADE는 추가하지 않았다. Service가 자식부터 삭제하는 기존 순서를 유지한다.

## 검증 (2026-10-14)

로컬 PostgreSQL 16.14에서 생성 및 권한 SQL 적용 성공. 기존 실행 JAR를 `prod`와 서비스 계정으로 실행하여 Hibernate validate 및 서버 시작 성공. 서비스 계정의 CRUD/ID 생성, DDL 차단, 초기 SQL 재적용 실패 확인. 로컬 검증은 루프백 연결을 사용했고 RDS 및 AWS TLS 환경은 별도 검증 대상이다. Hibernate validate는 모든 FK, 길이, 기본값, 인덱스를 검사하는 것은 아니다.
