# GitHub Java 소스 대조표

확인일: 2026-10-08. 10개 저장소의 Java 파일 16개를 실제 구현과 테스트 중심으로 확인했다. 아래 링크는 확인한 커밋으로 고정했다. 저장소 인기도나 별 개수 대신 유지관리 주체, 구현과 대응 테스트, 현재 과제와의 관련성을 기준으로 선정했다.

## 사용하는 방법

현재 작업에 관련된 행만 읽는다. 이 표의 “적용 판단”은 관찰한 소스를 우리 프로젝트에 맞춰 해석한 기준이며 해당 저장소의 보편적 규칙을 의미하지 않는다. Java 버전·의존성·어노테이션은 적용 전에 실제 프로젝트와 대조한다.

| 출처 (커밋 고정 Java 파일) | 관찰한 패턴 | 적용 판단과 제외 범위 |
| --- | --- | --- |
| [spring-projects/spring-petclinic / OwnerController.java](https://github.com/spring-projects/spring-petclinic/blob/500158f732419217507c7656904b8e6aa1bcc0d6/src/main/java/org/springframework/samples/petclinic/owner/OwnerController.java) | 명시적 생성자·final 의존성, 폼 검증 실패 분기와 성공 후 이동 | 입력·뷰 흐름을 명확히 한다. repository 직접 호출·엔티티 바인딩을 모든 앱에 강제하지 않는다. |
| [spring-projects/spring-petclinic / OwnerControllerTests.java](https://github.com/spring-projects/spring-petclinic/blob/500158f732419217507c7656904b8e6aa1bcc0d6/src/test/java/org/springframework/samples/petclinic/owner/OwnerControllerTests.java) | MockMvc로 상태·뷰·모델·필드 오류·redirect와 경계 입력 검증 | 컨트롤러 계약을 검증한다. 와일드카드 import·JPA 의존성은 가져오지 않는다. |
| [spring-guides/gs-serving-web-content / GreetingController.java](https://github.com/spring-guides/gs-serving-web-content/blob/de04dc825d8a802f18a3fecc6ceb33b369d2dffa/complete/src/main/java/com/example/servingwebcontent/GreetingController.java) | 요청 파라미터 → Model → 뷰 이름의 작은 MVC 메서드 | 단순 화면 연결은 작은 컨트롤러로 구현하며 불필요한 서비스·DAO를 만들지 않는다. |
| [spring-guides/gs-validating-form-input / WebController.java](https://github.com/spring-guides/gs-validating-form-input/blob/1bde007f44727f3c21a9882f1c3435ea51de95ad/complete/src/main/java/com/example/validatingforminput/WebController.java) | 입력 검증과 BindingResult, 실패 시 폼 반환 | 폼 오류 표시·입력 보존을 확인한다. 예제의 MVC 설정 책임까지 복사하지 않는다. |
| [spring-guides/gs-validating-form-input / PersonForm.java](https://github.com/spring-guides/gs-validating-form-input/blob/1bde007f44727f3c21a9882f1c3435ea51de95ad/complete/src/main/java/com/example/validatingforminput/PersonForm.java) | 폼 객체에 필수·길이·최솟값 조건 선언 | 필요한 입력 계약을 명시한다. validation 의존성이나 개인정보 포함 toString을 자동 추가하지 않는다. |
| [spring-guides/gs-testing-web / GreetingController.java](https://github.com/spring-guides/gs-testing-web/blob/0fa8dd2e860953a625d60650060e1bf6f4e2242b/complete/src/main/java/com/example/testingweb/GreetingController.java) | 직접 작성한 생성자와 서비스 호출 위임 | 필요한 의존성을 생성자로 전달한다. 생성자를 직접 쓸지 Lombok으로 만들지는 대상 서비스의 방식을 따른다. |
| [spring-guides/gs-testing-web / WebMockTest.java](https://github.com/spring-guides/gs-testing-web/blob/0fa8dd2e860953a625d60650060e1bf6f4e2242b/complete/src/test/java/com/example/testingweb/WebMockTest.java) | 협력 서비스 대체와 RestTestClient 응답 대조 | 이 스냅샷은 MockMvc 예제가 아니다. 테스트 클라이언트·어노테이션 패키지는 실제 의존성에 맞춘다. |
| [spring-projects/spring-framework / ResponseEntityExceptionHandler.java](https://github.com/spring-projects/spring-framework/blob/2c4183c327bf700b704cbb5d64c569df9ebfd1a5/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/method/annotation/ResponseEntityExceptionHandler.java) | 예외 종류별 위임, 상태·헤더·본문 책임 분리 | 필요한 API 오류 처리를 모은다. 단순 홈 화면에 거대한 공통 예외 계층을 만들지 않는다. |
| [junit-team/junit-framework / Assertions.java](https://github.com/junit-team/junit-framework/blob/99a00b9bb82723d5aa573942b15618ec3f3ab396/junit-jupiter-api/src/main/java/org/junit/jupiter/api/Assertions.java) | 예외 assertion의 타입·메시지 계약 | assertThrows의 안내 메시지는 기대 예외 메시지가 아니다. 반환 예외의 메시지는 필요할 때 별도로 검증한다. |
| [junit-team/junit-framework / AssertThrows.java](https://github.com/junit-team/junit-framework/blob/99a00b9bb82723d5aa573942b15618ec3f3ab396/junit-jupiter-api/src/main/java/org/junit/jupiter/api/AssertThrows.java) | 실제 예외 반환, 기대·실제 타입과 원인 보존 | 원인을 보존하고 구체적으로 실패를 보고한다. 프레임워크 내부 catch(Throwable)을 앱에 복제하지 않는다. |
| [assertj/assertj / Iterables_assertContainsExactly_Test.java](https://github.com/assertj/assertj/blob/329fb6aad1572185a938f04da9a6202cbacbd0f5/assertj-core/src/test/java/org/assertj/core/internal/iterables/Iterables_assertContainsExactly_Test.java) | 빈 값·null·순서·중복·크기의 분리된 시나리오 | 컬렉션 계약의 경계를 검증한다. 밑줄 테스트 이름·내부 Mockito 검증 방식을 강제하지 않는다. |
| [mybatis/mybatis-3 / DefaultSqlSession.java](https://github.com/mybatis/mybatis-3/blob/34147d0bd2f5ed0016ef367c92b25e174149326b/src/main/java/org/apache/ibatis/session/defaults/DefaultSqlSession.java) | selectOne의 0/1/다건 구분, final 의존성과 예외 원인 보존 | 단건 조회 계약을 구분한다. MyBatis 도입·null 반환·수동 세션 관리를 모든 앱에 강제하지 않는다. |
| [google/guava / ImmutableList.java](https://github.com/google/guava/blob/49300093df01df7d7bea5f1d657ecf58fbc4f596/guava/src/com/google/common/collect/ImmutableList.java) | copyOf의 순서·null·복사 계약 | 변경 가능성을 의도적으로 정하고 JDK 기능을 먼저 검토한다. 원소까지 깊은 불변성이라고 설명하지 않는다. |
| [google/guava / ImmutableListTest.java](https://github.com/google/guava/blob/49300093df01df7d7bea5f1d657ecf58fbc4f596/guava-tests/test/com/google/common/collect/ImmutableListTest.java) | 복사 뒤 원본 변경, 빈 값·단일값·null 경계 검증 | 방어적 복사가 필요하면 실제 원본 변경으로 검증한다. 레거시 테스트 상속 구조는 가져오지 않는다. |
| [apache/commons-lang / Validate.java](https://github.com/apache/commons-lang/blob/32dc4c501e3acba29d53a466eebd611bb2f093a5/src/main/java/org/apache/commons/lang3/Validate.java) | 인자·상태·인덱스 오류 구분과 JDK null 검사 활용 | 실패 이유를 구분한다. 입력 오류를 무조건 NPE로 만들거나 별도 유틸리티 의존성을 추가하지 않는다. |
| [apache/commons-lang / ValidateTest.java](https://github.com/apache/commons-lang/blob/32dc4c501e3acba29d53a466eebd611bb2f093a5/src/test/java/org/apache/commons/lang3/ValidateTest.java) | 범위 내부·경계·범위 밖 입력과 메시지 검증 | 경계 자체도 테스트한다. 메시지는 계약일 때 검증하며 깊은 Nested 구조를 강제하지 않는다. |

## 로컬 규칙과 대조

공통 코드 규칙은 [AGENT.md](../../../../.AGENTS/AGENT.md)에 둔다. 외부 소스의 탭·2칸 들여쓰기·와일드카드 import를 따라 전체 파일을 다시 포맷하지 않는다. 공백 4칸, 대상 서비스의 생성자 주입 방식, SLF4J와 한글 주석을 유지한다.

- 입력 정책: null·빈 값·범위 밖 입력이 실패인지 허용값인지 API와 호출자가 결정한다.
- 결과 정책: 누락·단건·다건, 순서·중복·가변성의 의미를 명시한다.
- 실패 정책: 예외 종류와 cause를 보존하고 HTTP 오류와 내부 예외를 구분한다.
- 검증 정책: 공개 동작과 필요한 회귀 조건을 검증한다. 소스 구현 자체를 복사한 테스트를 만들지 않는다.

원문 소스는 저장소에 복사하지 않았다. 나중에 코드 일부를 재사용할 때는 해당 커밋의 라이선스·고지 의무를 먼저 확인한다. 이 대조표를 읽었다는 사실을 그 라이브러리를 설치하거나 현재 앱에 기능을 구현했다는 의미로 사용하지 않는다.
