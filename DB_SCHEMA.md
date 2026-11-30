# MySQL 데이터 모델 — 제안

MySQL 8 계열, InnoDB, `utf8mb4`. 업무 테이블 ID는 `BINARY(16)` UUID이며 API에서 문자열 UUID로 변환한다. 시각은 UTC `DATETIME(6)`. 실제 마이그레이션과 제약식은 구현 단계에 작성한다. 전문·답변은 민감 업무 데이터로 보고 접근을 제한한다. 아래 컬럼은 MVP의 기준이며 새 컬럼은 [SPEC.md](SPEC.md)·[API_SPEC.md](API_SPEC.md)와 함께 변경한다.

## 계정과 이용권

| 테이블 | 주요 컬럼(타입) | 제약·용도 |
| --- | --- | --- |
| `users` | `id BINARY(16) PK`, `email VARCHAR(254)`, `password_hash VARCHAR(255)`, `role VARCHAR(16)`, `status VARCHAR(16)`, `created_at DATETIME(6)` | 정규화 이메일 UNIQUE. 역할 `USER/ADMIN`; 상태 `ACTIVE/DISABLED`. 관리자는 공개 가입 불가. |
| `vouchers` | `id BINARY(16) PK`, `code_hash BINARY(32)`, `owner_user_id BINARY(16) NULL FK users`, `total_uses INT`, `remaining_uses INT`, `expires_at DATETIME(6) NULL`, `redeemed_at DATETIME(6) NULL`, `created_at DATETIME(6)`, `version BIGINT` | 코드 해시 UNIQUE. 발급 시 소유자 없음. 등록 시 소유자 설정. `0 ≤ remaining_uses ≤ total_uses`; `version` 낙관 잠금 또는 행 잠금으로 동시 차감 보호. |
| `audit_events` | `id BINARY(16) PK`, `actor_user_id BINARY(16) NULL FK users`, `event_type VARCHAR(40)`, `subject_type VARCHAR(32)`, `subject_id BINARY(16) NULL`, `occurred_at DATETIME(6)`, `metadata JSON` | 발급·등록·차감·복구·진단 실패 기록. 원문 코드·비밀번호·문서 전문 기록 금지. |

`vouchers.status`는 별도 컬럼 없이 `owner_user_id`, 만료 시각, 잔여 횟수로 응답 시 `UNREDEEMED/ACTIVE/EXHAUSTED/EXPIRED`를 계산한다. 발급 응답에서만 원문 코드를 반환하고 저장하지 않는다. 사용자는 본인 소유 이용권만 조회한다.

## 문서와 진단

| 테이블 | 주요 컬럼(타입) | 제약·용도 |
| --- | --- | --- |
| `documents` | `id BINARY(16) PK`, `owner_user_id BINARY(16) NULL FK users`, `title VARCHAR(200)`, `body_text LONGTEXT`, `body_sha256 BINARY(32)`, `created_at DATETIME(6)` | 공개 데모 문서만 소유자 NULL 가능. 원문 길이 제한과 보관 정책은 구현 전 확정. |
| `diagnosis_runs` | `id BINARY(16) PK`, `document_id BINARY(16) FK documents`, `owner_user_id BINARY(16) NULL FK users`, `voucher_id BINARY(16) NULL FK vouchers`, `idempotency_key VARCHAR(100) NULL`, `request_hash BINARY(32) NULL`, `status VARCHAR(16)`, `panel_size SMALLINT`, `seed VARCHAR(100)`, `public_demo BOOLEAN`, `failure_code VARCHAR(40) NULL`, `created_at/started_at/completed_at DATETIME(6)`, `refunded_at DATETIME(6) NULL`, `lease_until DATETIME(6) NULL`, `attempt_count SMALLINT` | 개인 진단은 소유자·이용권 필수, 데모만 NULL 가능. 소유자+멱등키 UNIQUE. 같은 키·다른 요청 해시는 `409`. `status`는 `QUEUED/RUNNING/COMPLETED/FAILED`; `panel_size`는 45/120/160/500. 공개 데모는 완료·운영 승인된 행만 표시. |
| `run_personas` | `run_id BINARY(16) FK diagnosis_runs`, `persona_id BINARY(16) FK personas`, `seed_order INT`, `score DECIMAL(5,2) NULL`, `critical_count INT`, `decision VARCHAR(16) NULL` | 복합 PK `(run_id,persona_id)`, `(run_id,seed_order)` UNIQUE. 결정값 `ACCEPT/REJECT/UNSURE` 또는 NULL. |

## 합성 패널과 근거

| 테이블 | 주요 컬럼(타입) | 제약·용도 |
| --- | --- | --- |
| `personas` | `id BINARY(16) PK`, `display_name VARCHAR(100)`, `age SMALLINT`, `age_band VARCHAR(16)`, `sex VARCHAR(16)`, `province VARCHAR(40)`, `occupation VARCHAR(120)`, `investment_band VARCHAR(16)`, `wealth_band VARCHAR(16)`, `financial_narrative TEXT`, `profile_summary TEXT`, `life_narrative TEXT`, `interests TEXT`, `big_five JSON NULL`, `license_source VARCHAR(255)` | 합성·배포 허용 데이터만 적재. 구간값: `AGE_19_39/AGE_40_64/AGE_65_PLUS`, `DEPOSIT/INDIRECT/DIRECT`, `HIGH/ASSET/LOW`. |
| `clauses` | `id BINARY(16) PK`, `run_id BINARY(16) FK diagnosis_runs`, `sequence_no INT`, `category VARCHAR(60)`, `source_excerpt TEXT`, `importance SMALLINT`, `risk_rank INT NULL` | `(run_id,sequence_no)` UNIQUE. 실행 시 추출된 조항 스냅샷. |
| `questions` | `id BINARY(16) PK`, `run_id BINARY(16) FK diagnosis_runs`, `clause_id BINARY(16) FK clauses`, `sequence_no INT`, `prompt TEXT`, `expected_answer TEXT` | `(run_id,sequence_no)` UNIQUE. `clause_id`가 같은 실행에 속하는지 서비스 검증. |
| `answers` | `id BINARY(16) PK`, `run_id BINARY(16) FK diagnosis_runs`, `question_id BINARY(16) FK questions`, `persona_id BINARY(16) FK personas`, `answer_text TEXT`, `grade VARCHAR(20)`, `critical_misunderstanding BOOLEAN`, `confidence TINYINT NULL`, `rationale TEXT` | `(question_id,persona_id)` UNIQUE. `grade`: `FULL/PARTIAL/MISUNDERSTOOD`; `confidence` 1–5. 참여 패널과 질문의 동일 실행 여부 검증. |
| `run_metrics` | `id BINARY(16) PK`, `run_id BINARY(16) FK diagnosis_runs`, `scope VARCHAR(16)`, `dimension_key VARCHAR(120)`, `respondents INT`, `average_score DECIMAL(5,2) NULL`, `standard_error DECIMAL(6,3) NULL`, `understanding_gap_rate DECIMAL(5,2) NULL`, `critical_count INT`, `comparable BOOLEAN`, `calculated_at DATETIME(6)` | `(run_id,scope,dimension_key)` UNIQUE. `scope`: `OVERALL/SEGMENT/CLAUSE`. `dimension_key`는 명시적 규칙으로 생성하며 표시용 집계는 답변에서 재계산 가능. |
| `rewrites` | `id BINARY(16) PK`, `run_id BINARY(16) FK diagnosis_runs`, `clause_id BINARY(16) FK clauses`, `original_text TEXT`, `rewritten_text TEXT`, `rationale TEXT`, `created_at DATETIME(6)` | `(run_id,clause_id)` UNIQUE. 원문과 수정 초안을 함께 보관. |
| `reports` | `run_id BINARY(16) PK FK diagnosis_runs`, `storage_key VARCHAR(500)`, `content_sha256 BINARY(32)`, `generated_at DATETIME(6)` | 완료 후 한 개 PDF. 파일은 DB 밖의 접근 제한 저장소에 둔다. |

## 인덱스와 삭제

- `personas(age_band,investment_band,wealth_band,sex,province)`, `diagnosis_runs(owner_user_id,created_at)`, `diagnosis_runs(public_demo,status,created_at)`, `answers(run_id,persona_id)`, `answers(run_id,question_id,critical_misunderstanding)`, `clauses(run_id,risk_rank)`, `audit_events(occurred_at,event_type)`.
- 이름·직업 검색은 초기에는 제한된 `LIKE`와 인덱스 활용 범위를 측정한다. 대용량 검색 엔진 도입은 성능 확인 후 결정한다.
- 자식 근거가 있는 실행은 임의 물리 삭제하지 않는다. 보관 기한 도래 시 순서 있는 삭제 작업과 감사 기록을 사용한다. 기한 자체는 미확정이다.
- Spring Session JDBC의 `SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES`는 라이브러리 제공 마이그레이션을 따르는 인프라 테이블이다. 업무 엔티티와 JPA 연관을 만들지 않는다.
