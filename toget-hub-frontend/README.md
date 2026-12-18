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


