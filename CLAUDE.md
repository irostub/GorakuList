# AI 작업 규칙

새 프로젝트 표준(STANDARDS.md)을 따른다. 기획은 `docs/SPEC.md`이고, 승인된 단계만 구현한다.

## 이 저장소의 규칙
- 백엔드는 `backend/`(Gradle, Kotlin DSL). 테스트는 `cd backend && ./gradlew test`. JDK 25.
- 패키지는 `me.nirobase.goraku` 아래 기능별(`store/`, `machine/`, `cs/` ...).
- 엔티티를 바꾸면 같은 커밋에 Flyway 마이그레이션 `V<n>__<설명>.sql`을 쓴다. 머지된 마이그레이션은 고치지 않는다. H2(`MODE=PostgreSQL`)와 PostgreSQL 둘 다에서 도는 표준 SQL만 쓴다.
- API를 바꾸면 테스트가 `docs/openapi.json`을 다시 쓴다. 그 파일을 같이 커밋한다.
- 화면은 Thymeleaf(SSR)이고 `frontend/`는 없다(SPEC 참고).
- 비밀값(Discord 웹훅 등)은 환경변수로만 받는다. 코드·문서·커밋에 값을 쓰지 않는다. 가게·기계 시드와 테스트 데이터는 가짜 값만 쓴다.
- 이 저장소는 공개다. 서버 주소, 계정, 내부 경로를 쓰지 않는다.
- 테스트는 꼭 필요한 곳만(스모크, API 명세, 핵심 쿼리·규칙). 기존 테스트를 지우거나 약하게 만들지 않는다.
