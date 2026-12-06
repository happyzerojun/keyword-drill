<div align="center">
  <h1>⌨️ keyword-drill</h1>
  <p><a href="https://github.com/happyzerojun/keyword-drill/actions/workflows/ci.yml"><img src="https://github.com/happyzerojun/keyword-drill/actions/workflows/ci.yml/badge.svg?branch=main" alt="CI"></a></p>
  <p><strong>정보처리기사 실기 핵심 키워드를 "떨어지는 키워드 받아 적기" 게임으로 반복하는 학습 데모</strong></p>
  <p>🧪 <b>테스트</b> 23개 &nbsp;·&nbsp; 🔁 SM-2 간격 반복 &nbsp;·&nbsp; 💾 H2 파일 DB(로컬) / PostgreSQL(운영), 실측 RSS 약 270MB</p>
</div>

틀린 키워드는 10분 뒤, 맞힌 키워드는 1일, 6일, 그 뒤로 점점 긴 간격으로 다시 나와요.

- 문제 37개(데이터베이스, 소프트웨어 설계, 테스트, 보안, 네트워크)는 모두 직접 쓴 개념 설명이에요. 기출문제 원문은 저작권 확인 전까지 쓰지 않아요.
- 로그인 없이 익명 학습자 id(브라우저 localStorage)로 동작해요.

## 🎯 한눈에 보기

| 문제 | 해결 | 증거 |
|---|---|---|
| 네트워크가 불안해 **같은 답이 두 번** 제출된다 | `attempt(learner_id, client_attempt_id)` UNIQUE, 같은 제출이면 처음 결과를 그대로 반환(멱등) | 테스트 `같은_제출id를_두_번_보내면_한_번만_반영된다` |
| 여러 카드를 **동시에** 제출하면 복습 상태 갱신이 유실된다 | `review_state.version` 낙관적 락, 충돌은 트랜잭션 밖(`AnswerFacade`)에서 최대 3번 재시도 | README "일부러 망가뜨려 보기" 1번 |
| 재시도를 `@Transactional` 안에 두면 **롤백 표시된 트랜잭션**이 터진다 | 재시도를 트랜잭션 밖 Facade로 분리 | "일부러 망가뜨려 보기" 2번 (`UnexpectedRollbackException`) |
| 정답이 응답에 실려 **개발자 도구로 보인다** | 세션 응답에 정답을 넣지 않고, 떠올리기 모드는 해시만 내려줌 | `세션은_정답을_내려주지_않는다`, `게임_풀은_떠올리기_모드에서_정답_원문을_주지_않고_해시만_준다` |
| 오타 하나로 오답이 되면 **학습 의욕이 꺾인다** | 띄어쓰기·대소문자·기호 무시, 동의어 허용, 4글자 이상은 한 글자 오타를 TYPO(정답 처리, 복습 간격은 덜 늘림) | 채점 규칙 테스트(`띄어쓰기_대소문자_기호는_무시한다` 등) |

## 💻 Tech Stack

| 구분 | 기술 |
|---|---|
| **Backend** | ![Java 21](https://img.shields.io/badge/Java_21-007396?style=flat&logo=openjdk&logoColor=white) ![Spring Boot 3.4](https://img.shields.io/badge/Spring_Boot_3.4-6DB33F?style=flat&logo=springboot&logoColor=white) ![Spring Data JPA](https://img.shields.io/badge/Spring_Data_JPA-6DB33F?style=flat&logo=spring&logoColor=white) ![Gradle](https://img.shields.io/badge/Gradle-02303A?style=flat&logo=gradle&logoColor=white) |
| **Database** | ![H2](https://img.shields.io/badge/H2_파일_DB-09476B?style=flat&logo=h2database&logoColor=white) ![PostgreSQL](https://img.shields.io/badge/PostgreSQL_운영-4169E1?style=flat&logo=postgresql&logoColor=white) |
| **Frontend** | ![HTML_CSS_JS](https://img.shields.io/badge/HTML_CSS_JS-E34F26?style=flat&logo=html5&logoColor=white) (단일 페이지 게임) |
| **Infra / CI** | ![Docker](https://img.shields.io/badge/Docker-2496ED?style=flat&logo=docker&logoColor=white) ![Render](https://img.shields.io/badge/Render-46E3B7?style=flat&logo=render&logoColor=black) ![Neon](https://img.shields.io/badge/Neon-00E599?style=flat&logo=postgresql&logoColor=black) ![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?style=flat&logo=githubactions&logoColor=white) |

## ✨ 화면

**▶ 내레이션 시연 영상 (52초, 목소리·배경음 포함)**

https://github.com/user-attachments/assets/e5ff0b66-9902-4cf3-a161-a58e3a61ed41

<sub>재생이 안 되면 [영상 파일](docs/demo/narrated.mp4)을 열어 주세요.</sub>

**GIF**

`./gradlew bootRun`으로 띄운 앱을 자동으로 조작해 녹화했어요. 받아쓰기 모드에서 떨어지는 키워드를 입력해 잡고(일부러 틀린 입력도 섞음), 게임을 끝내면 점수와 놓친 키워드가 나와요. 영상: [docs/demo/demo.mp4](docs/demo/demo.mp4)

<img src="docs/demo/demo.gif" width="360" alt="keyword-drill 시연"/>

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
23개. 주요 항목: 채점 규칙, SM-2 간격, 헤더 없는 요청 401, 정답 비노출, 틀린 카드 10분 뒤 복습, 같은 제출 2번 → 1건, 같은 제출 동시 10건 → 1건, 다른 제출 동시 10건 → 갱신 유실 없음, 통계.

## 일부러 망가뜨려 보기
1. `ReviewState`의 `@Version`을 지우고 동시 제출 테스트를 돌려 보기 → correctCount가 10보다 작게 나오는(갱신 유실) 것을 확인.
2. `AnswerFacade` 재시도를 `AnswerService` 안(`@Transactional` 메서드 안)으로 옮겨 보기 → 롤백 표시된 트랜잭션 때문에 `UnexpectedRollbackException`이 나는 것을 확인.
