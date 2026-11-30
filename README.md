# 모의창구형 독립 백엔드 설계

금융상품 설명서의 이해도 진단을 제공할 **독립적인 REST API 서비스**의 초기 프로젝트다. 공개 데모에서 관찰한 화면을 참고했지만 원본 서비스의 내부 구현을 복제하거나 확인했다고 주장하지 않는다. 현재는 기동 가능한 Spring Boot 골격과 공통 구조만 있으며 업무 기능 F01–F10은 아직 구현되지 않았다.

## 범위와 문서

| 문서 | 내용 |
| --- | --- |
| [ANALYSIS.md](ANALYSIS.md) | 공개 관찰, 근거, 한계 |
| [SPEC.md](SPEC.md) | 기능 ID, 규칙, 범위 |
| [API_SPEC.md](API_SPEC.md) | REST 계약과 예시 |
| [DB_SCHEMA.md](DB_SCHEMA.md) / [ERD.md](ERD.md) | 저장 구조와 관계 |
| [ARCHITECTURE.md](ARCHITECTURE.md) | 모듈, 비동기 처리, 운영 |
| [SECURITY.md](SECURITY.md) | 세션 인증, 권한, 데이터 보호 |
| [TEST_PLAN.md](TEST_PLAN.md) | 기능별 검증 |
| [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md) | 개발 순서와 완료 기준 |
| [AGENTS.md](AGENTS.md) | AI 개발 규칙 |

## 현재 개발 환경과 실행

- Java 21, Spring Boot 4.2.0, Gradle Wrapper 9.7.1, Spring Web MVC, Spring Data JPA, Spring Security, Validation, Spring Session JDBC, MySQL Driver, springdoc OpenAPI/Swagger UI 3.2.1.
- Windows PowerShell에서 `./gradlew.bat test`로 테스트한다. 전역 Gradle 설치는 필요 없다. [VS Code 작업](.vscode/tasks.json)의 `Gradle test`도 사용할 수 있다.
- `./gradlew.bat bootRun --args=--spring.profiles.active=local`로 로컬 서버를 실행한다. 기본 포트는 18080이다. `http://localhost:18080/api/v1/system/status`, `/actuator/health`, `/swagger-ui.html`에서 확인한다. [VS Code 작업](.vscode/tasks.json)의 `Spring Boot local`도 같은 명령이다.
- `local`은 메모리 H2, `test`는 별도 메모리 H2를 사용한다. `dev`와 `prod`는 MySQL을 사용하며 DB 연결값을 환경 변수로 받는다. [예시 환경 변수](.env.example)는 실제 비밀번호를 담지 않는다. `.env` 파일은 자동으로 읽지 않으므로 실행 환경에 별도로 주입한다.
- `dev` 실행 전 MySQL DB·계정과 세션 스키마를 준비해야 한다. 현재 MySQL 마이그레이션과 업무 테이블은 없으며 MySQL 연결 실행은 아직 검증하지 않았다. `prod`는 Swagger를 비활성화한다.

2026-12-01 현재 컴퓨터 점검: Java 21과 Git이 설치되어 있고 MySQL 서비스 및 로컬 3306 포트가 동작한다. MySQL CLI와 전역 Gradle 명령은 PATH에서 발견되지 않았다. Docker CLI/Compose는 설치되어 있으나 Docker 엔진은 실행되지 않았다.

이 프로젝트 폴더는 독립 Git 저장소다. [.gitignore](.gitignore)는 `.env`, `.env.local`, `application-secret*.yml`, 빌드 결과물을 제외한다. GitHub에 올리기 전에는 `git status`로 추가 대상 파일 목록을 확인한다.

### 패키지 구조

`com.example.modu.system`에는 `controller`, `service`, `dto` 구현과 향후 사용할 `entity`, `repository` 패키지가 있다. `account`, `voucher`, `diagnosis`, `persona`, `report`는 후속 기능을 위한 도메인 경계다. `common`에는 응답 봉투, 오류 처리, 요청 ID, 보안 기본값, OpenAPI 설정이 있다. 임시 점검 API인 F00 외 업무 API는 의도적으로 차단되어 있다.

개발·운영에서 동일한 DB 마이그레이션 도구를 사용할 계획이다. Flyway 또는 Liquibase, 모델 제공자, 보고서 저장소는 [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md)의 미확정 결정이다.

## 주요 결정

같은 사이트의 브라우저 클라이언트를 우선 대상으로 서버 저장 세션 쿠키와 CSRF 보호를 제안한다. 공개 데모·합성 패널만 익명 조회가 가능하다. 개인 진단과 보고서는 소유자만 조회한다. 유료 결제 연동은 범위 밖이며, 관리자 발급 이용권으로 진단 횟수를 관리한다. 인증·결제·공유의 실제 원본 구현은 확인하지 못했다.

## 문서 상태

F00 상태 API와 공통 골격만 구현됐다. F01–F10 기능·엔드포인트·테이블은 **구현 제안**이다. 관찰 사실은 [ANALYSIS.md](ANALYSIS.md)에만 근거와 함께 정리했다. 요구사항 변경 시 [SPEC.md](SPEC.md)의 기능 ID를 기준으로 API, DB, 테스트, 개발 계획을 함께 갱신한다.
