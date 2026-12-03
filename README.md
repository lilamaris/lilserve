# lilserve — 좌석 예약 서비스

[![CI](https://github.com/lilamaris/lilserve/actions/workflows/ci.yml/badge.svg)](https://github.com/lilamaris/lilserve/actions/workflows/ci.yml)
![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)

스터디룸 좌석 예약 서비스의 백엔드 API 입니다.

## 스택

Java 21, Spring Boot 4.1.1, Gradle(Kotlin DSL, convention plugin), Spring Data JPA, PostgreSQL 18, Flyway, JUnit 6.1.3, AssertJ, Mockito, Testcontainers, Docker

## 아키텍처

헥사고날(Ports & Adapters) 아키텍처를 Gradle 멀티 모듈로 분리했습니다.

```mermaid
flowchart LR
    client([Client]) -->|/api/v1/...| web

    subgraph monolith [reservation-service]
        web[web<br/>컨트롤러, DTO, ProblemDetail]
        persistence[persistence<br/>JPA 어댑터, 리포지토리]
        application[application<br/>유스케이스, 포트, 서비스]
        domain[domain<br/>엔티티, ID, Flyway 마이그레이션]
        kernel[kernel<br/>조건 검증, 페이지네이션]
    end

    launcher[launcher<br/>앱 실행, Docker 이미지] --> web
    launcher --> persistence
    web --> application
    persistence -->|implements out ports| application
    application --> domain
    domain --> kernel
    web --> kernel
    persistence --> kernel
```

| 모듈 | 역할 | 의존성 |
| --- | --- | --- |
| `kernel` | 값 조건 검증(`Precondition`), 예외, `CursorPage`/`OffsetPage` | Spring 의존성 없음 |
| `reservation-service:domain` | 도메인 및 Id 타입 정의, `db/migration` | `kernel`, `jakarta.persistence-api` |
| `reservation-service:application` | `port/in`, `port/out`, 서비스, 시간 구간 값 객체 | `domain`, `kernel` |
| `reservation-service:persistence` | JPA 어댑터, 리포지토리로 out port 구현, 매핑, 트랜잭션, 동시성 테스트 | `application`, `domain`, `kernel` |
| `reservation-service:web` | 컨트롤러, DTO record, 예외 매핑 | `application`, `domain`, `kernel` |
| `reservation-service:launcher` | `SpringApplication.run`, actuator, OpenTelemetry 설정, Docker 이미지 | 위 4개 모듈 전부 |

## 실행

### Docker

```bash
./gradlew :reservation-service:launcher:bootJar
cp docker/.env.example docker/.env
docker compose -f docker/compose.yaml up -d --build
```

## 테스트

```bash
./gradlew test                                              # 전체
./gradlew :reservation-service:application:test             # 유스케이스 단위 (DB 불필요)
./gradlew :reservation-service:persistence:test             # Testcontainers PostgreSQL
./gradlew clean build                                       # spotless + test + 커버리지 검증
./gradlew spotlessApply
```

### 환경변수

| 변수 | 기본값 | 용도 |
| --- | --- | --- |
| `LILSERVE_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/lilserve` | JDBC 연결 (Compose에서는 서비스 이름으로 지정) |
| `LILSERVE_DATASOURCE_USERNAME` / `_PASSWORD` | `lilserve` | 앱·DB 공용 자격 증명 |
| `LILSERVE_TIMEZONE` | `UTC` | 예약 날짜·벽시각을 절대 시각으로 해석할 운용 시간대 |
| `LILSERVE_MANAGEMENT_SERVER_PORT` | `8081` | actuator 전용 포트 |
| `LILSERVE_TRACING_SAMPLING` | `1` | 트레이스 샘플링 비율 (0.0–1.0) |
| `MANAGEMENT_OPENTELEMETRY_LOGGING_EXPORT_OTLP_ENDPOINT` | 설정 안 함 | 지정할 때만 OTLP 로그 export 생성 |
| `MANAGEMENT_OPENTELEMETRY_TRACING_EXPORT_OTLP_ENDPOINT` | 설정 안 함 | 지정할 때만 OTLP 트레이스 export 생성 |

## API

| 메서드 | 경로 | 요청 요지 | 성공 |
| --- | --- | --- | --- |
| `POST` | `/api/v1/rooms` | `code`, `name` | `201` |
| `GET` | `/api/v1/rooms` | `name`, `code`, `page=0`, `size=20` | `200` |
| `GET` | `/api/v1/rooms/{roomId}` | | `200` |
| `PUT` | `/api/v1/rooms/{roomId}` | 메타데이터 | `200` |
| `PATCH` | `/api/v1/rooms/{roomId}/code` | `code` | `200` |
| `DELETE` | `/api/v1/rooms/{roomId}` | 소프트 삭제 | `204` |
| `POST` | `/api/v1/rooms/{roomId}/restore` | 삭제 취소 | `200` |
| `POST` | `/api/v1/seats` | `roomId`, `code` | `201` |
| `GET` | `/api/v1/seats` | `roomId`, `page`, `size` | `200` |
| `GET` | `/api/v1/seats/available` | `roomId`, `targetDate`, `scheduleIds` | `200` |
| `GET` | `/api/v1/seats/{seatId}` | | `200` |
| `PATCH` | `/api/v1/seats/{seatId}/code` | `code` | `200` |
| `DELETE` | `/api/v1/seats/{seatId}` | 소프트 삭제 | `204` |
| `POST` | `/api/v1/seats/{seatId}/restore` | 삭제 취소 | `200` |
| `POST` | `/api/v1/schedules` | `roomId`, `dayOfWeek`, `startAt`, `endAt` | `201` |
| `POST` | `/api/v1/schedules/batch` | 슬롯 목록 | `201` |
| `GET` | `/api/v1/schedules` | `roomId`, `now` (요일 슬롯과 활성 차단) | `200` |
| `PUT` | `/api/v1/schedules/{scheduleId}` | 시간/요일 | `200` |
| `DELETE` | `/api/v1/schedules/{scheduleId}` | 소프트 삭제 | `204` |
| `POST` | `/api/v1/reservations` | `roomId`, `seatId`, `scheduleIds`, `reservationDate` | `201` |
| `POST` | `/api/v1/blackouts` | `roomId`, `startsAt`, `endsAt`, `reason` | `201` |
| `PATCH` | `/api/v1/blackouts/{blackoutScheduleId}/period` | 차단 구간 | `200` |
| `PATCH` | `/api/v1/blackouts/{blackoutScheduleId}/reason` | 사유 | `200` |
| `DELETE` | `/api/v1/blackouts/{blackoutScheduleId}` | 소프트 삭제 | `204` |

## 오류 응답

| 상태 | 원인 |
| --- | --- |
| `400` | 요청 본문 검증 실패, application 계층의 `IllegalArgumentException`, 선언되지 않은 API 버전 |
| `404` | 존재하지 않거나 요청 상태가 아닌 대상 |
| `409` | 코드 중복, DB 제약이 거부한 경합 |

본문 형태:
```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "room code is already used."
}
```

## 문서

- [docs/domain/reservation-modeling.md](docs/domain/reservation-modeling.md) - 예약/점유 모델,
  겹침 방어 방법 비교, 최종 ER 다이어그램
- [AGENTS.md](AGENTS.md): 에이전트 코드 규칙(검증·DTO·테스트), 마이그레이션 규칙, 이슈/PR/커밋 절차

## 라이센스

MIT
