# REST API 명세 — 제안 v1

기본 경로 `/api/v1`, JSON UTF-8. 모든 ID는 문자열 UUID, 시각은 UTC ISO 8601이다. 목록은 `page`(0부터), `size`(기본 20, 최대 50)와 `{items,page,size,totalItems,totalPages}`를 사용한다. JSON 성공 응답은 공통 `{ "data": ... }` 봉투로 감싼다. 아래 예시 JSON은 `data`의 내용이며, PDF와 `204`에는 봉투가 없다. `POST` 생성은 `201`, 비동기 신청은 `202`다. Swagger/OpenAPI 문서는 구현 시 `/swagger-ui.html`과 `/v3/api-docs`로 제공하되 운영 공개 여부를 설정한다.

## 인증과 오류

같은 사이트 브라우저를 위한 서버 세션 쿠키를 사용한다. 상태 변경 요청은 CSRF 토큰을 `X-CSRF-TOKEN` 헤더로 보낸다. `GET /auth/csrf`가 토큰을 반환한다. 세션 쿠키는 `HttpOnly; Secure; SameSite=Lax`를 제안한다. 로그인 응답 본문에 액세스 토큰을 넣지 않는다. 상세 근거는 [SECURITY.md](SECURITY.md).

```json
{"error":{"code":"VOUCHER_EXHAUSTED","message":"사용 가능한 진단 횟수가 없습니다.","requestId":"req-...","details":{}}}
```

오류 상태: `400` 형식 오류, `401` 미인증, `403` 권한 없음, `404` 미존재 또는 비공개 자원 은닉, `409` 중복·상태 충돌, `422` 의미 검증 실패, `429` 요청 제한, `500` 내부 오류, `503` 일시적 작업 불가. 외부 모델 응답·스택 추적은 오류에 포함하지 않는다.

## 엔드포인트 목록

| 기능 | 메서드·경로 | 권한 | 요청 | 응답 |
| --- | --- | --- | --- | --- |
| F00 | `GET /system/status` | 공개 | - | 기동 상태 `{ "data": { "status": "UP" } }` |
| F01 | `GET /demos` | 공개 | `page,size` | 공개 완료 진단 요약 목록 |
| F01/F07 | `GET /runs/{runId}` | 공개 데모/소유자 | - | 진단 메타데이터·상태·종합 결과 |
| F02 | `GET /personas` | 공개 | `ageBand,investmentBand,wealthBand,sex,province,q,page,size` | 합성 패널 목록 |
| F02 | `GET /personas/{personaId}` | 공개 | - | 합성 인물 상세 |
| F03 | `GET /auth/csrf` | 공개 | - | CSRF 토큰; 세션 생성 가능 |
| F03 | `POST /auth/register` | 공개 | `email,password` | `201` 사용자 요약 및 세션 쿠키 |
| F03 | `POST /auth/login` | 공개 | `email,password` | `200` 사용자 요약 및 새 세션 쿠키 |
| F03 | `POST /auth/logout` | 사용자/관리자 | - | `204`, 세션 폐기 |
| F03 | `GET /me` | 사용자/관리자 | - | 현재 사용자 요약 |
| F04 | `POST /vouchers/redeem` | 사용자 | `code` | `200` 이용권 요약 |
| F04 | `GET /vouchers` | 사용자 | `page,size` | 본인 이용권 목록 |
| F04 | `POST /admin/vouchers` | 관리자 | `totalUses,expiresAt` | `201` 발급 ID와 일회성 코드 |
| F05 | `POST /runs` | 사용자 | `Idempotency-Key` 헤더; 제목·텍스트·규모·시드·이용권 | `202` 진단 ID·상태 |
| F07 | `GET /runs` | 사용자 | `page,size,status` | 본인 진단 목록 |
| F08 | `GET /runs/{runId}/segments` | 공개 데모/소유자 | `wealthBand` 선택 | 세그먼트 집계 |
| F08 | `GET /runs/{runId}/clauses` | 공개 데모/소유자 | `page,size` | 조항·질문·집계 목록 |
| F08 | `GET /runs/{runId}/clauses/{clauseId}/answers` | 공개 데모/소유자 | `page,size,grade,criticalOnly` | 해당 조항 답변 근거 목록 |
| F08 | `GET /runs/{runId}/rewrites` | 공개 데모/소유자 | `page,size` | 조항별 원문·수정 초안 |
| F08 | `GET /runs/{runId}/panel` | 공개 데모/소유자 | `q,criticalOnly,sort,page,size` | 참여 합성 인물과 점수 목록 |
| F08 | `GET /runs/{runId}/panel/{personaId}` | 공개 데모/소유자 | - | 그 인물의 문항별 답변·채점 |
| F09 | `GET /runs/{runId}/report` | 공개 데모/소유자 | - | 보고서 메타데이터 |
| F09 | `GET /runs/{runId}/report.pdf` | 공개 데모/소유자 | - | `application/pdf` 파일 |
| F10 | `GET /admin/audit-events` | 관리자 | `eventType,page,size` | 감사 사건 목록 |

`/runs/{runId}` 이하의 결과·보고서 API는 `COMPLETED` 상태에서만 가능하다. 처리 중에는 `409 RUN_NOT_COMPLETED`를 반환한다. 공개 데모가 아닌 타인의 ID는 `404`로 처리한다. `sort`는 `RISK_DESC`(기본) 또는 `SEED_ASC`; 다른 값은 `400`이다.

## 대표 요청·응답

### 패널 조회 F02

`GET /api/v1/personas?ageBand=AGE_19_39&investmentBand=DEPOSIT&page=0&size=20`

```json
{"items":[{"id":"a6f99da8-7d98-4c8b-a384-20de8a4ad7bd","displayName":"합성 인물 A","age":29,"sex":"FEMALE","province":"부산","investmentBand":"DEPOSIT","wealthBand":"LOW"}],"page":0,"size":20,"totalItems":100,"totalPages":5}
```

상세 응답에는 `ageBand`, `occupation`, `financialNarrative`, `profileSummary`, `lifeNarrative`, `interests`, `bigFive`를 추가한다. 공개 배포가 허용된 합성 자료만 포함한다.

### 이용권 발급·등록 F04

`POST /api/v1/admin/vouchers` 본문 `{"totalUses":5,"expiresAt":"2027-12-31T23:59:59Z"}`. 발급 응답의 `code`는 **한 번만** 표시한다. DB에는 검증용 해시만 저장한다.

`POST /api/v1/vouchers/redeem` 본문 `{"code":"XXXX-..."}` → `{"id":"...","totalUses":5,"remainingUses":5,"status":"ACTIVE","expiresAt":"..."}`. 이미 등록된 코드는 `409 VOUCHER_ALREADY_REDEEMED`다.

### 진단 신청·조회 F05/F07

```http
POST /api/v1/runs
Idempotency-Key: 7d79eec7-4894-4ea4-9837-e31539d04d08
X-CSRF-TOKEN: ...
Content-Type: application/json
```

```json
{"title":"상품 설명서 초안","documentText":"검토할 설명서의 원문 텍스트 ...","panelSize":160,"seed":"optional-seed","voucherId":"0ee70931-7d90-4baf-9c25-1e3277d35556"}
```

`202 Accepted` 응답:

```json
{"id":"b62e1f3e-93b9-44e4-b347-46fe0dbbd529","status":"QUEUED","panelSize":160,"createdAt":"2026-12-01T00:00:00Z","statusUrl":"/api/v1/runs/b62e1f3e-93b9-44e4-b347-46fe0dbbd529"}
```

같은 사용자·멱등키·요청 본문을 다시 보내면 기존 실행을 `200`으로 반환한다. 같은 키로 다른 본문을 보내면 `409 IDEMPOTENCY_CONFLICT`다.

`GET /runs/{runId}`는 `id,title,status,panelSize,createdAt,completedAt,failureCode,summary`를 반환한다. `summary`는 완료 전 `null`; 완료 후 `averageScore`, `criticalCount`, `lowestSegment`, `topRiskClauseId`를 포함한다. `failureCode`는 실패 시에만 안전한 코드다.

### 결과·근거 F08

`GET /runs/{runId}/clauses`의 항목은 `clauseId,sequence,category,sourceExcerpt,importance,riskRank,understandingGapRate,criticalCount,questions[{id,prompt,expectedAnswer}]`를 포함한다. `GET /clauses/{clauseId}/answers`의 항목은 `personaId,questionId,answerText,grade,criticalMisunderstanding,confidence,rationale`를 포함한다. `grade`는 `FULL`, `PARTIAL`, `MISUNDERSTOOD`다.

`GET /runs/{runId}/segments`는 `{dimensions:["ageBand","investmentBand","wealthBand"],cells:[{key,respondents,averageScore,standardError,comparable}],overallAverageScore}` 형태다. `GET /runs/{runId}/rewrites` 항목은 `clauseId,originalText,rewrittenText,rationale`다. `GET /runs/{runId}/panel` 항목은 `personaId,displayName,age,investmentBand,score,criticalCount,decision`; 상세는 그 인물의 `answers[]`를 추가한다. 점수의 계산식은 [SPEC.md](SPEC.md)의 미확정 항목으로 남긴다.

### 보고서 F09

메타데이터: `{"runId":"...","generatedAt":"...","format":"PDF","downloadUrl":"/api/v1/runs/.../report.pdf"}`. PDF는 `Content-Disposition: attachment`로 제공한다. 아직 생성 중이면 `409 RUN_NOT_COMPLETED`, 보고서 생성 실패는 `503 REPORT_UNAVAILABLE`이다.
