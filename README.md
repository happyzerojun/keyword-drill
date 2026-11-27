# keyword-drill

정보처리기사 실기 핵심 키워드를 "설명 보고 키워드 적기" 게임으로 반복하는 데모. 틀린 키워드는 10분 뒤, 맞힌 키워드는 1일, 6일, 그 뒤로 점점 긴 간격으로 다시 나온다(SM-2 간격 반복).

- 문제 37개(데이터베이스, 소프트웨어 설계, 테스트, 보안, 네트워크)는 모두 직접 쓴 개념 설명이다. 기출문제 원문은 저작권 확인 전까지 쓰지 않는다.
- 로그인 없이 익명 학습자 id(브라우저 localStorage)로 동작. 카카오 로그인은 shoe-fit 뼈대에서 가져올 예정.

## 실행 (맥·윈도우 공통, 설치는 JDK 21만)
```bash
./gradlew bootRun          # 윈도우: gradlew.bat bootRun
# http://localhost:8080
```
- DB는 파일 H2(`./data/`)라 MySQL·Docker 없이 돈다. 초기화하려면 `data/` 폴더를 지운다.
- 8GB 윈도우 노트북 기준으로 가볍게 잡았다: 앱 힙 256MB(`-Xmx256m`, SerialGC), Gradle 데몬 512MB, 데몬 끔. 실측 RSS 약 270MB.
- 운영: `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (PostgreSQL, 예: Neon 무료).
- 마이그레이션을 H2·PostgreSQL 공용 문법으로 바꿨다. 예전 버전을 한 번 실행했다면 `data/` 폴더를 지우고 다시 실행한다.

## 무료 배포 (Render + Neon)
1. Neon에서 프로젝트를 만들고 연결 정보를 확인한다. `DB_URL=jdbc:postgresql://<host>/<db>?sslmode=require`, `DB_USERNAME`, `DB_PASSWORD`.
2. Render에서 New → Web Service → GitLab 저장소 선택 → Runtime: Docker, Instance: Free.
3. Environment에 위 3개 값을 넣고 배포한다. `PORT`는 Render가 넣어 준다.
- 15분 동안 요청이 없으면 잠들고, 첫 요청에 약 1분 걸려 깬다. 데이터는 Neon에 있어서 사라지지 않는다.

## API
| 메서드 | 경로 | 설명 |
|---|---|---|
| POST | /api/learners | 익명 학습자 생성 → `learnerId` |
| GET | /api/exams/IPE_PRACTICAL | 주제 목록과 문제 수 |
| GET | /api/topics/{topicId}/session?size=10 | 복습 카드 먼저, 남는 자리는 새 카드. 정답은 안 내려줌 |
| POST | /api/cards/{cardId}/answers | `{clientAttemptId(UUID), input}` → 채점(CORRECT/TYPO/WRONG), 다음 복습일 |
| GET | /api/me/stats | 주제별 정답률, 자주 틀린 키워드 5개 |

학습자 API는 `X-Learner-Id` 헤더 필수. 오류 응답은 `{code, message}`: `LEARNER_REQUIRED`(401), `LEARNER_NOT_FOUND`(401), `CARD_NOT_FOUND`(404), `ATTEMPT_ID_REUSED`(409), `ANSWER_CONFLICT`(409), `INVALID_REQUEST`(400).

## 설계 메모 (면접 포인트)
- 채점: 띄어쓰기·대소문자·기호 무시, 동의어 허용, 4글자 이상은 한 글자 오타·이웃 글자 뒤바뀜을 TYPO(정답 처리, 복습 간격은 덜 늘림).
- 트랜잭션: 제출 기록(attempt)과 복습 상태(review_state)를 한 트랜잭션에서 저장. 하나라도 실패하면 둘 다 롤백.
- 중복 제출: `attempt(learner_id, client_attempt_id)` UNIQUE. 같은 제출이 다시 오면 처음 결과를 그대로 돌려준다(멱등).
- 동시 제출: `review_state.version` 낙관적 락. 충돌·UNIQUE 위반은 트랜잭션 밖(AnswerFacade)에서 최대 3번 재시도.
- 인덱스: 복습 조회 `review_state(learner_id, due_at)`, 기록 조회 `attempt(learner_id, created_at)`.

## 테스트
```bash
./gradlew test
```
17개: 채점 규칙, SM-2 간격, 헤더 없는 요청 401, 정답 비노출, 틀린 카드 10분 뒤 복습, 같은 제출 2번 → 1건, 같은 제출 동시 10건 → 1건, 다른 제출 동시 10건 → 갱신 유실 없음, 통계.

## 일부러 망가뜨려 보기
1. `ReviewState`의 `@Version`을 지우고 동시 제출 테스트를 돌려 보기 → correctCount가 10보다 작게 나오는(갱신 유실) 것을 확인.
2. `AnswerFacade` 재시도를 `AnswerService` 안(`@Transactional` 메서드 안)으로 옮겨 보기 → 롤백 표시된 트랜잭션 때문에 `UnexpectedRollbackException`이 나는 것을 확인.
