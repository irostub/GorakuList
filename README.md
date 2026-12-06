# goraku (gorakulist)

한국 오락실 찾기 서비스. Spring Boot 4 / JDK 25 / PostgreSQL 한 앱이 JSON API와(2단계부터) Thymeleaf 서버 렌더 화면을 함께 낸다. 기획은 [docs/SPEC.md](docs/SPEC.md).

현재 3단계(검색 개선)까지 구현했다. 화면은 `backend/src/main/resources/templates`(Thymeleaf)와 `static/`(CSS, 작은 JS)에 있고 빌드 도구가 없다.

| 경로 | 화면 |
|---|---|
| `/` | 홈 |
| `/search` | 검색·필터(`q`(초성 가능), `city1`, `city2`, `card=K&card=N`, `closed=1`, `machine={id}`, `sort=near&lat=&lng=`, `page`). `/detail-search`는 여기로 301 |
| `/machine/{id}` | 그 기계(와 하위 기계)가 있는 가게. 없는 기계는 404 |
| `/region/{city1}`, `/region/{city1}/{city2}` | 지역별 가게. 가게가 없는 지역은 404 |
| `GET /api/v1/suggest?q=` | 자동완성(가게·기계 최대 10개) |
| `/store/{id}` | 가게 상세 |
| `/cs`, `/policies/privacy`, `/policies/toc` | 고객문의, 약관 |
| `/sitemap.xml`, `/robots.txt` | 가게·지역·기계 경로 포함. 사이트 주소는 `goraku.site-url`(환경변수 `GORAKU_SITE_URL`) |

## 로컬 실행
JDK 25가 필요하다.

```bash
cd backend
./gradlew bootRun --args='--spring.profiles.active=preview'   # H2 + 가짜 데이터, 포트 8080
./gradlew test                                                  # 테스트(H2). docs/openapi.json 도 다시 쓴다
```

- 헬스체크: `/actuator/health`
- API 명세: `/v3/api-docs`, preview 프로필에서는 `/swagger-ui.html`

## 프로필
| 프로필 | DB |
|---|---|
| (기본, 운영) | PostgreSQL, 환경변수로 접속 |
| `test` | H2 메모리 |
| `preview` | H2 메모리 + `db/seed/` 가짜 데이터 |

## 환경변수
| 이름 | 설명 |
|---|---|
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | 운영 DB 접속(배포 도구가 채운다) |
| `GORAKU_DISCORD_WEBHOOK_URL` | 고객문의를 받을 Discord 웹훅 주소 |

## 구조
- `backend/` Spring Boot(Gradle). DB 스키마는 Flyway(`src/main/resources/db/migration`), 엔티티를 바꾸면 마이그레이션을 같이 쓴다.
- `docs/openapi.json` API 명세. 테스트가 생성하고 커밋한다(CI가 같은지 확인).
- `deploy/service.yaml` 배포 정보.
- `Dockerfile`, `.github/workflows/` PR 검사(테스트, 명세 비교, 이미지 빌드)와 master 이미지 빌드.
