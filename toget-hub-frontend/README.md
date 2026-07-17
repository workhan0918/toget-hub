# toget'hub Frontend

React 18 + TypeScript + Redux Toolkit + React Router + Tailwind CSS 기반 프론트엔드 기본 골격.

## 실행

```
npm install
npm run dev
```

`vite.config.ts`에서 `/api` 요청을 `http://localhost:8080`(Spring Boot 백엔드)으로 프록시하도록 설정되어 있음. 백엔드 포트가 다르면 수정 필요.

## 구조

```
src/
  app/            # Redux store, typed hooks
  api/            # axios 인스턴스 (JWT 인터셉터 포함)
  features/auth/  # 인증 slice (login thunk)
  routes/         # 라우터, ProtectedRoute
  pages/          # 화면 단위 컴포넌트 (Login/Dashboard/Project/TaskBoard)
  types/          # 공통 타입 (User, Project, Task 등)
  styles/         # Tailwind 진입 CSS
```

## 확정되지 않아 임시로 처리한 부분

- API 엔드포인트 경로(`/auth/login` 등)는 실제 API 설계서 기준으로 재확인 필요
- 페이지 컴포넌트는 UI 없이 최소 마크업만 있음. Figma 시안 확정 후 교체 예정
- `types/index.ts`의 필드는 최소 가정치이며 ERD/API 설계서와 대조 필요
- 백엔드 프록시 포트(8080)는 실제 Spring Boot 설정과 일치하는지 확인 필요

## 알아둘 점 (사실 기반 참고)

JWT를 localStorage에 저장하는 방식은 구현이 간단하지만 XSS 공격에 취약하다는 것이 일반적으로 알려진 트레이드오프임. httpOnly 쿠키 방식은 CSRF 대응이 추가로 필요한 대신 XSS에는 더 안전함. 현재는 요청한 대로 localStorage 방식으로 구현되어 있으니, 포트폴리오 문서(요건정의서 등)에 이 트레이드오프를 인지하고 선택했다는 점을 기록해두면 SI 기업 면접에서 설득력이 있을 것으로 보임 — 이 문장은 의견임.
