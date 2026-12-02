# goraku — SPEC (초안, 사용자 승인 전)

작성 2026-12-02. 대상 저장소 `irostub/gorakulist`(통합). `irostub/goraku-client`는 deprecated(이번 작업 뒤 README에 안내, 보관 처리는 사용자).

## 목표
- 한국 오락실 찾기 서비스 `goraku.nirobase.me`를 **저장소 하나, 이미지 하나**로 옮긴다(현재 백엔드·화면이 저장소 2개, 컨테이너 2개).
- 모든 페이지를 **서버에서 HTML로 렌더(SSR)**해서 검색엔진 노출을 지금보다 낫게 한다.
- 검색을 쉽게 만든다: 검색창 하나, 초성, 자동완성, URL에 남는 필터, 내 주변.
- 홈서버 표준 배포(`deploy/service.yaml` + `deploy-new-service` + 자동 배포)에 올린다.

## 범위
- 백엔드: Spring Boot 2.7/Java 11 → **Spring Boot 4/JDK 25**, 모듈 3개(api-server, admin-server, domain) → 하나. `javax` → `jakarta`.
- 화면: Next.js 13(goraku-client) → **Spring Boot + Thymeleaf SSR + 작은 JS(빌드 도구 없음)**.
- DB: PostgreSQL 그대로, **Flyway 도입**(V1 = 현재 운영 스키마).
- 검색 개선(아래 "검색").
- 고객문의(Discord 웹훅, 이미지 첨부) 유지.
- SEO: sitemap.xml, robots.txt, OG, canonical, JSON-LD(가게 = `LocalBusiness`/`EntertainmentBusiness`).

## 하지 않을 것
- admin-server(하는 일 없음) — 삭제.
- 예전 Thymeleaf 화면(현재 api-server의 `templates/`)은 새로 쓰는 화면으로 대체(재사용하지 않음).
- 지도 임베드: 지금처럼 **카카오맵 링크**만(지도 SDK·키 추가 없음).
- 로그인·회원·가게 편집 화면(데이터 편집은 지금처럼 DB 직접 / 별도 단계).
- 디자인 새단장: 1차는 **지금 화면 구성 유지**. 색·톤(검정·노랑 등)은 별도 단계에서 사용자와 정한다.

## STANDARDS와 다른 점 (사유)
| 항목 | STANDARDS | goraku | 사유 |
|---|---|---|---|
| 화면 | `frontend/` React 19 + Vite SPA | `src/main/resources/templates`(Thymeleaf) + `static/` JS | 사용자 요구: SSR 중요. 배포 템플릿이 이미지·프로세스 하나라 Node SSR(Next.js)은 맞지 않음. lotto-monitoring과 같은 구성 |
| API 명세 테스트 | `/v3/api-docs` → `docs/openapi.json` | JSON API(자동완성 등)가 작아 **유지**(명세 테스트 포함) | 표준 그대로 |
| 저장소 구조 | `backend/`, `frontend/` | `backend/`만(화면은 `backend/src/main/resources/templates`·`static`) | 프론트 빌드가 없어서. 나머지 구조(docs/, deploy/, Dockerfile, CI)는 표준 그대로 |

## 화면 (모두 SSR, URL이 상태를 가짐)
| 경로 | 내용 |
|---|---|
| `/` | 검색창(자동완성), 바로가기(지역·인기 기계), 랜덤 추천 가게 |
| `/search?q=&city1=&city2=&card=&closed=1&page=` (`q`, `city1`, `city2`(city1이 있을 때만), `card`(반복 또는 쉼표, K/N/S/T/A), `closed=1`(폐업 포함), `page`(1부터)). `machine`(기계 id, 그 기계와 하위 기계), `sort=near&lat=&lng=`(범위 밖·숫자 아님이면 무시) | 검색 결과 목록(카드), 필터 패널, 페이지 이동. 필터를 바꾸면 URL이 바뀜(뒤로가기·공유 가능) |
| `/store/{id}` | 가게 상세: 이름, 주소(카카오맵 길찾기 링크), 영업시간, 연락처·트위터·웹사이트, 카드 네트워크, 기계 목록(대수·설명), 정보 수정 요청 링크. OG·JSON-LD |
| `/region/{city1}` `/region/{city1}/{city2}` | 지역별 가게 목록(검색 노출용 정적 경로) |
| `/machine/{id}` | 기계별 설치 가게 목록 |
| `/cs` | 고객문의 폼(+ 가게 정보 오류 신고 `?storeId=`), 이미지 첨부 → Discord 웹훅 |
| `/policies/privacy`, `/policies/toc` | 약관(문구는 지금 goraku-client 것을 그대로 옮김) |
| `/sitemap.xml`, `/robots.txt` | 가게·지역·기계 경로 포함 |

- 화면 문구는 **지금 goraku-client 문구를 그대로** 옮긴다. 새 문구가 필요하면 후보를 사용자에게 먼저 보낸다.
- JS는 `static/js/`의 작은 모듈: 자동완성, 필터 토글, "내 주변"(브라우저 위치 → URL `lat,lng`). JS가 꺼져 있어도 검색·필터는 폼 제출로 동작.

## 검색
지금: 가게 이름·기계 이름 `LIKE '%…%'`(대문자 변환), 카드 네트워크·지역·영업 여부 필터, 결과 정렬 `id asc`.

바꿀 것
- **검색창 하나로** 가게 이름·주소·지역·기계(한/영/약칭)를 함께 찾는다. 결과 정렬: 이름 일치 > 기계 일치 > 주소·지역 일치 → 이름순.
- **정규화 검색 칼럼**(`search_text`): NFC, 소문자, 공백·기호 제거(한글·영문·숫자만). 가게 = 이름+주소+시/도+구/군, 기계 = 한글 이름+약칭+영문 이름. 저장·수정 시 엔티티 콜백이 채움. 기존 행은 Flyway Java 마이그레이션(V2_1)이 채우고, 앱 시작 때도 NULL 인 행을 채운다(운영 전환에서 마이그레이션 뒤에 데이터를 넣기 때문, 멱등).
- **순위·구현**: 이름 일치 > 기계 일치 > 주소·지역 일치 → 이름순 → id. 조건에 맞는 가게를 JPQL(exists 서브쿼리, H2·PostgreSQL 공통)로 가져와 순위·거리 정렬·쪽 나누기는 앱에서 한다(가게 수 규모상 충분, 서비스에서 10분 캐시). 키워드가 없으면 이름순(이전: id순).
- **초성 검색**: 입력이 초성만이면(`ㅌㄷ`) 초성 칼럼(`search_chosung`)으로 찾는다.
- **자동완성** `GET /api/v1/suggest?q=` → 가게·기계 후보 최대 10개(JSON).
- **필터**(모두 URL 쿼리): 2단계 구현은 `q, city1, city2, card`(반복 또는 쉼표, K/N/S/T/A), `closed=1`(폐업 포함, 기본은 영업 중만), `page`(1부터). `machine`(기계 id), `sort=near&lat=&lng=`.
- **내 주변**: 위도·경도를 문자열 → `DOUBLE PRECISION` 칼럼(`lat`, `lng`)으로 바꾸고(Flyway V3 + Java 마이그레이션 V3_1, 한국 범위 위도 33~39·경도 124~132 안의 숫자만, 변환 실패 행은 NULL로 두고 id만 로그로 보고, 문자열 칼럼은 그대로 둠), 거리순(하버사인) 정렬은 앱에서 계산. 좌표 없는 가게는 맨 뒤. PostgreSQL 전용 기능(pg_trgm, PostGIS)은 쓰지 않는다(H2 테스트 호환, STANDARDS).
- 쿼리 테스트: H2(`MODE=PostgreSQL`)로 검색·필터·정렬 결과를 정확한 값으로 단언.

## API (JSON, 화면 보조용)
| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/api/v1/suggest?q=` | 자동완성 |
| GET | `/api/v1/stores?…`(검색과 같은 파라미터) | 검색 결과 JSON(지금 클라이언트가 쓰던 `/api/v1/store/integration-search` 대체) |
| GET | `/api/v1/stores/{id}` | 가게 상세 JSON |
| POST | `/api/v1/cs` (multipart) | 고객문의 |
| GET | `/actuator/health` | 헬스체크(배포 템플릿) |
- 기존 API 정리(사용자 결정 2026-12-02): 화면이 쓰지 않는 API는 **삭제**한다. 나중에 쓸 수 있는 것만 남기고 `@Deprecated` + "현재 화면에서 미사용, 남겨 둔 이유" 주석을 단다. 분류 목록은 1단계 PR 본문에 적는다.

## 엔티티 (현재 JPA 기준, 1단계에서 그대로)
- `Store`: id, city1, city2, name, address, uptime, isop, latitude, longitude(문자열), contact, twitter, website, thumbnail, `NetworkType`(embedded: k, n, s, t, a)
- `Machine`: id, koName, shortName, enName, category(`RHYTHM`, `FIGHT`, `RACING`, `SHOOTING`, `ACTION`, `PUZZLE`, `CASUAL`, `SPORTS`, `ETC`), company, description, parent(자기 참조)
- `StoreMachine`: id, store, machine, machineCount, description
- 3단계 추가 칼럼: `store.search_text`, `store.search_chosung`, `store.lat`/`store.lng`(DOUBLE), `machine.search_text`, `machine.search_chosung`

## 단계 계획
| 단계 | PR | 내용 | 확인 |
|---|---|---|---|
| 1 (하루 안) | 통합 뼈대 | Gradle 하나, Spring Boot 4/JDK 25, admin-server·예전 템플릿 삭제, domain+api 합침, `jakarta`, Flyway V1(운영 스키마), `test`/`preview` 프로필(H2 + 가짜 가게 시드), 기존 JSON API 유지, `deploy/service.yaml`, Dockerfile, CI 2개(PR Check, Build and Push), **예전 SSH 배포 job 삭제** | 스모크·명세 테스트, 기존 API 응답 형태 테스트 |
| 2 | SSR 화면 | `/`, `/search`, `/store/{id}`, `/cs`, 약관, sitemap/robots/OG/JSON-LD. 지금 화면 구성·문구 유지(홈은 현재 클라이언트 구성 그대로, 랜덤 추천 가게는 새 문구가 필요해 보류) | 미리보기(모바일·데스크톱), 페이지별 200·메타 |
| 3 (구현됨) | 검색 개선 | 정규화·초성 칼럼(V2), 좌표 숫자화(V3), 자동완성, 필터, 내 주변, 지역·기계 경로 | 쿼리 단위 테스트(H2) |
| 4 | 배포 전환 | 아래 "배포" | 운영 확인 |
| 5(선택) | 디자인 | 색·톤 새단장(사용자와 문구·색 먼저 합의) | 미리보기 |

## 배포
- 서브도메인 **`goraku.nirobase.me`(그대로)**, 공개(Access 없음).
- `deploy/service.yaml`: `name: gorakulist`, `subdomain: goraku`, `image: ghcr.io/irostub/gorakulist`, `port: 8080`, `health.path: /actuator/health`, `database: true`, `volume: false`, `access: false`, `env`: `GORAKU_DISCORD_WEBHOOK_URL`(고객문의 웹훅, 값은 서버 `.env`).
- **전환 순서**(사용자가 서버에서, 명령은 Claude가 정리)
  1. 지금 goraku DB 이름·계정 확인(Claude는 goraku 컨테이너를 볼 권한이 없음).
  2. 머지 → 이미지 빌드.
  3. 도메인은 **`goraku.nirobase.me` 그대로**(사용자 결정). `deploy-new-service`는 nginx `server_name`·사이트 파일·인증서·DNS 레코드·DB·역할·서비스 폴더가 이미 있으면 거부한다(코드 확인). 그래서 **점검 시간(약 10~15분)**을 두고: 예전 goraku nginx 사이트·DNS 레코드를 내림(백업) → `sudo deploy-new-service gorakulist`(DNS·인증서·nginx 새로 생성). 단계별 명령과 되돌리기 명령은 4단계 직전에 정리한다.
     - 지금 DB 이름이 `gorakulist`와 겹치면 service.yaml의 `name`만 다르게(예: `goraku`) 한다(도메인과 무관).
     - 필요한 정보는 DB 이름·계정 이름뿐(비밀번호 불필요): `sudo -u postgres psql -Atc "select datname from pg_database where not datistemplate"`
  4. 데이터 복사: 기존 DB → 새 서비스 DB(`pg_dump --data-only` → `psql`, 같은 서버 안). Flyway V1이 스키마를 만들고 데이터만 넣는다.
  5. 새 서비스 확인(가게 수·상세·검색) → 도메인 전환 → 예전 컨테이너 2개(goraku-api, goraku-front)와 compose 정리(명령 안내, 되돌리기 포함).
- GHCR: 예전 이미지는 `ghcr.io/rainbow-flavor/...`. 새 이미지는 `ghcr.io/irostub/gorakulist`(저장소가 옮겨졌으므로 이 이름으로 새로 쌓임).

## 테스트
- 스모크 1(Flyway V1 + `ddl-auto=validate`), API 명세 1(`docs/openapi.json`)
- 검색 쿼리(H2): 이름·주소·기계·초성·필터·정렬, 좌표 변환 마이그레이션
- 기존 JSON API 응답 형태 유지 테스트(1단계)
- 지금 테스트 4개는 새 구조로 옮기거나 같은 내용을 새 테스트가 대신함(지우거나 약하게 하지 않음, reviewer 확인)

## 열린 질문
1. 지금 goraku DB 이름·계정 이름(4단계 직전에 확인, 비밀번호 불필요)
2. 점검 시간 시각(4단계 직전에 결정)
