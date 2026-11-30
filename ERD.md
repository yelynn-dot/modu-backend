# 엔티티 관계도 — 제안

[DB_SCHEMA.md](DB_SCHEMA.md)의 업무 테이블을 시각화한 것이다. 실선 관계는 FK, `diagnosis_runs`와 `run_personas` 등 결과 데이터는 한 진단의 근거를 구성한다. 세션 인프라 테이블은 도식에서 생략했다.

```mermaid
erDiagram
    users ||--o{ vouchers : owns
    users ||--o{ documents : uploads
    users ||--o{ diagnosis_runs : requests
    users ||--o{ audit_events : acts
    vouchers ||--o{ diagnosis_runs : funds
    documents ||--o{ diagnosis_runs : analyzed_in
    diagnosis_runs ||--o{ run_personas : selects
    personas ||--o{ run_personas : participates
    diagnosis_runs ||--o{ clauses : extracts
    diagnosis_runs ||--o{ questions : asks
    clauses ||--o{ questions : supports
    diagnosis_runs ||--o{ answers : records
    questions ||--o{ answers : receives
    personas ||--o{ answers : gives
    diagnosis_runs ||--o{ run_metrics : aggregates
    diagnosis_runs ||--o{ rewrites : proposes
    clauses ||--o| rewrites : rewritten_as
    diagnosis_runs ||--o| reports : produces

    users {
      binary16 id PK
      varchar email UK
      varchar password_hash
      varchar role
    }
    vouchers {
      binary16 id PK
      binary32 code_hash UK
      binary16 owner_user_id FK
      int total_uses
      int remaining_uses
    }
    documents {
      binary16 id PK
      binary16 owner_user_id FK
      varchar title
      longtext body_text
    }
    diagnosis_runs {
      binary16 id PK
      binary16 document_id FK
      binary16 owner_user_id FK
      binary16 voucher_id FK
      varchar status
      boolean public_demo
    }
    personas {
      binary16 id PK
      varchar display_name
      varchar age_band
      varchar investment_band
      varchar wealth_band
    }
    run_personas {
      binary16 run_id PK,FK
      binary16 persona_id PK,FK
      decimal score
    }
    clauses {
      binary16 id PK
      binary16 run_id FK
      int sequence_no
    }
    questions {
      binary16 id PK
      binary16 run_id FK
      binary16 clause_id FK
    }
    answers {
      binary16 id PK
      binary16 run_id FK
      binary16 question_id FK
      binary16 persona_id FK
    }
    run_metrics {
      binary16 id PK
      binary16 run_id FK
      varchar scope
      varchar dimension_key
    }
    rewrites {
      binary16 id PK
      binary16 run_id FK
      binary16 clause_id FK
    }
    reports {
      binary16 run_id PK,FK
      varchar storage_key
    }
    audit_events {
      binary16 id PK
      binary16 actor_user_id FK
      varchar event_type
    }
```

데모의 `owner_user_id`와 `voucher_id`는 NULL일 수 있다. 개인 진단에서는 필수다. 이 조건과 같은 실행에 속하는 질문·응답의 일치 여부는 DB 제약과 서비스 검증을 함께 사용한다. 관계선만으로 채점·시뮬레이션 방식이 확정되는 것은 아니다.
