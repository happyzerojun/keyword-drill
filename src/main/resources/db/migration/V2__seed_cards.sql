-- 모든 문제는 이 프로젝트에서 직접 쓴 개념 설명이다. 기출문제 원문은 쓰지 않는다(저작권 미확인).
INSERT INTO exam (code, name) VALUES ('IPE_PRACTICAL', '정보처리기사 실기');

INSERT INTO topic (exam_id, name, sort_order)
SELECT e.id, t.name, t.sort_order FROM exam e,
 (SELECT '데이터베이스' AS name, 1 AS sort_order UNION ALL
  SELECT '소프트웨어 설계', 2 UNION ALL
  SELECT '테스트', 3 UNION ALL
  SELECT '보안', 4 UNION ALL
  SELECT '네트워크', 5) t
WHERE e.code = 'IPE_PRACTICAL';

INSERT INTO card (topic_id, prompt, answer, aliases, explanation)
SELECT t.id, '트랜잭션 안의 작업은 모두 반영되거나, 하나도 반영되지 않아야 한다는 성질', '원자성', 'atomicity', 'ACID의 A. 중간에 실패하면 전부 롤백한다.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '트랜잭션이 끝난 뒤에도 데이터베이스가 정해진 규칙(제약 조건)을 지키는 상태로 남아야 한다는 성질', '일관성', 'consistency', 'ACID의 C.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '동시에 실행되는 트랜잭션이 서로의 중간 결과를 보지 못해야 한다는 성질', '격리성', '고립성|독립성|isolation', 'ACID의 I. 격리 수준으로 정도를 조절한다.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '커밋된 결과는 장애가 나도 사라지지 않아야 한다는 성질', '지속성', '영속성|durability', 'ACID의 D. 로그와 백업으로 보장한다.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '기본키를 이루는 속성은 NULL이거나 중복될 수 없다는 규칙', '개체 무결성', '개체무결성|entity integrity', '참조 무결성과 헷갈리지 말 것.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '외래키 값은 참조하는 테이블의 기본키에 있는 값이거나 NULL이어야 한다는 규칙', '참조 무결성', '참조무결성|referential integrity', 'FK 제약으로 보장한다.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '릴레이션에서 튜플(행)의 개수', '카디널리티', 'cardinality|기수', '속성(열)의 개수는 차수(degree).' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '릴레이션에서 속성(열)의 개수', '차수', 'degree', '튜플 수는 카디널리티.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '부분 함수 종속을 없애 완전 함수 종속을 만드는 정규화 단계', '제2정규형', '2nf|2정규형|제2 정규형', '1NF에서 부분 종속을 제거하면 2NF.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '이행적 함수 종속(A→B, B→C)을 없애는 정규화 단계', '제3정규형', '3nf|3정규형|제3 정규형', '2NF에서 이행 종속을 제거하면 3NF.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '하나의 데이터를 지우려다 원하지 않는 다른 데이터까지 함께 지워지는 이상 현상', '삭제 이상', '삭제이상|deletion anomaly', '갱신·삽입 이상과 함께 정규화로 해결한다.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '특정 테이블에 INSERT·UPDATE·DELETE가 일어날 때 자동으로 실행되는 절차', '트리거', 'trigger', '감사 로그 등에 쓰지만 남용하면 추적이 어렵다.' FROM topic t WHERE t.name = '데이터베이스'
UNION ALL SELECT t.id, '모듈 안의 요소들이 하나의 기능을 위해 얼마나 밀접하게 모여 있는지를 나타내는 정도', '응집도', 'cohesion', '높을수록 좋다. 결합도는 낮을수록 좋다.' FROM topic t WHERE t.name = '소프트웨어 설계'
UNION ALL SELECT t.id, '모듈과 모듈 사이가 서로 얼마나 의존하는지를 나타내는 정도', '결합도', 'coupling', '낮을수록 좋다.' FROM topic t WHERE t.name = '소프트웨어 설계'
UNION ALL SELECT t.id, '한 모듈이 다른 모듈의 내부 데이터나 코드를 직접 참조하거나 고치는, 가장 나쁜 결합', '내용 결합도', '내용결합도|content coupling', '결합도 강한 순: 내용 > 공통 > 외부 > 제어 > 스탬프 > 자료.' FROM topic t WHERE t.name = '소프트웨어 설계'
UNION ALL SELECT t.id, '클래스의 인스턴스가 오직 하나만 만들어지도록 보장하는 생성 패턴', '싱글톤', 'singleton|싱글턴', 'Spring 빈의 기본 스코프와 같은 생각.' FROM topic t WHERE t.name = '소프트웨어 설계'
UNION ALL SELECT t.id, '한 객체의 상태가 바뀌면 그 객체에 등록된 다른 객체들에게 자동으로 알리는 행위 패턴', '옵서버', '옵저버|observer', 'Spring의 ApplicationEvent가 비슷한 구조.' FROM topic t WHERE t.name = '소프트웨어 설계'
UNION ALL SELECT t.id, '객체 생성을 하위 클래스가 결정하도록 생성 메서드를 분리하는 패턴', '팩토리 메서드', '팩토리메서드|factory method', '생성 패턴.' FROM topic t WHERE t.name = '소프트웨어 설계'
UNION ALL SELECT t.id, '서로 맞지 않는 인터페이스를 가진 클래스를 함께 쓸 수 있도록 중간에서 변환하는 구조 패턴', '어댑터', 'adapter', '구조 패턴.' FROM topic t WHERE t.name = '소프트웨어 설계'
UNION ALL SELECT t.id, '복잡한 하위 시스템 앞에 단순한 창구 하나를 두는 구조 패턴', '퍼사드', 'facade|파사드', '구조 패턴.' FROM topic t WHERE t.name = '소프트웨어 설계'
UNION ALL SELECT t.id, '입력 범위를 같은 결과가 나올 그룹으로 나누고 그룹마다 대표값을 시험하는 블랙박스 기법', '동등 분할', '동등분할|동치 분할|동치분할|equivalence partitioning', '경계값 분석과 함께 자주 나온다.' FROM topic t WHERE t.name = '테스트'
UNION ALL SELECT t.id, '입력 범위의 끝 값과 그 바로 안팎의 값을 시험하는 블랙박스 기법', '경계값 분석', '경계값분석|boundary value analysis', '오류는 경계에서 많이 난다.' FROM topic t WHERE t.name = '테스트'
UNION ALL SELECT t.id, '하위 모듈이 아직 없을 때 그 자리를 대신하는 임시 모듈(하향식 통합에서 사용)', '스텁', 'stub', '상향식 통합에서 상위 모듈 대신은 드라이버.' FROM topic t WHERE t.name = '테스트'
UNION ALL SELECT t.id, '상위 모듈이 아직 없을 때 하위 모듈을 호출해 주는 임시 모듈(상향식 통합에서 사용)', '드라이버', 'driver', '하향식은 스텁.' FROM topic t WHERE t.name = '테스트'
UNION ALL SELECT t.id, '코드를 고친 뒤 이전에 잘 되던 기능이 망가지지 않았는지 다시 시험하는 것', '회귀 테스트', '회귀테스트|regression test', 'CI에서 자동으로 돌리는 테스트가 대표적.' FROM topic t WHERE t.name = '테스트'
UNION ALL SELECT t.id, '사용자 환경에서 개발자 없이 사용자가 직접 수행하는 인수 테스트', '베타 테스트', '베타테스트|beta test', '개발자 앞에서 하면 알파 테스트.' FROM topic t WHERE t.name = '테스트'
UNION ALL SELECT t.id, '입력값에 SQL 구문을 끼워 넣어 데이터베이스를 조작하는 공격', 'SQL 삽입', 'sql injection|sql인젝션|sql 인젝션|sql삽입', 'PreparedStatement(바인딩 변수)로 막는다.' FROM topic t WHERE t.name = '보안'
UNION ALL SELECT t.id, '게시판 등에 악성 스크립트를 넣어 다른 사용자의 브라우저에서 실행되게 하는 공격', 'XSS', '크로스 사이트 스크립팅|크로스사이트스크립팅|cross site scripting', '출력 시 이스케이프로 막는다.' FROM topic t WHERE t.name = '보안'
UNION ALL SELECT t.id, '같은 비밀번호라도 해시 값이 달라지도록 비밀번호에 덧붙이는 임의의 값', '솔트', 'salt', '레인보우 테이블 공격을 어렵게 한다.' FROM topic t WHERE t.name = '보안'
UNION ALL SELECT t.id, '암호화와 복호화에 같은 키를 쓰는 미국 표준 블록 암호(128비트 블록)', 'AES', 'advanced encryption standard', '대칭키 방식. DES의 후속.' FROM topic t WHERE t.name = '보안'
UNION ALL SELECT t.id, '큰 수의 소인수분해가 어렵다는 점을 이용한 공개키 암호', 'RSA', '', '비대칭키(공개키) 방식.' FROM topic t WHERE t.name = '보안'
UNION ALL SELECT t.id, '대량의 요청을 여러 곳에서 동시에 보내 서비스를 마비시키는 공격', 'DDoS', '분산 서비스 거부|분산서비스거부|ddos 공격', '한 곳에서 보내면 DoS.' FROM topic t WHERE t.name = '보안'
UNION ALL SELECT t.id, 'IP 주소를 보고 해당 장비의 MAC 주소를 알아내는 프로토콜', 'ARP', 'address resolution protocol', '반대(MAC→IP)는 RARP.' FROM topic t WHERE t.name = '네트워크'
UNION ALL SELECT t.id, '오류 보고와 진단 메시지를 주고받는 프로토콜(ping이 사용)', 'ICMP', 'internet control message protocol', '3계층(네트워크 계층).' FROM topic t WHERE t.name = '네트워크'
UNION ALL SELECT t.id, '사설 IP 주소를 공인 IP 주소로 바꿔 외부와 통신하게 하는 기술', 'NAT', 'network address translation', '공인 IP 부족 문제를 줄인다.' FROM topic t WHERE t.name = '네트워크'
UNION ALL SELECT t.id, 'OSI 7계층 중 종단 간 신뢰성 있는 전송과 흐름·오류 제어를 맡는 계층', '전송 계층', '전송계층|transport layer|4계층', 'TCP·UDP가 이 계층.' FROM topic t WHERE t.name = '네트워크'
UNION ALL SELECT t.id, 'TCP가 연결을 맺을 때 SYN, SYN+ACK, ACK를 주고받는 절차', '3-way handshake', '3웨이 핸드셰이크|3 way handshake|쓰리웨이 핸드셰이크|3방향 핸드셰이크', '종료는 4-way handshake.' FROM topic t WHERE t.name = '네트워크';
