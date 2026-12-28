> 생성: 2026-09-02 · 최종 수정: 2026-12-28

# kindergarten 도메인 마이그레이션 지시서

- 설계 근거: [`0010`](../adr/0010-신규-db-인스턴스-스키마-재작성.md)(신규 DB 인스턴스), [`0011`](../adr/0011-유치원-도메인-신규db-단발컷오버.md)(source of truth 전환), [`0012`](../adr/0012-신규-서버-v0-미제공-원칙.md)(신규 서버는 `v0`를 만들지 않는다 — 일반 정책). 컷오버 논의 배경은 [`docs/work/KD3-413-kindergarten-static-lookup.md`](../work/KD3-413-kindergarten-static-lookup.md).
- 원본: `daeng_v1_back`의 `kindergardeninfo/` 패키지. 조회 API의 실제 source of truth는 MySQL이 아니라 **Redis**였다(크롤링 JSON을 적재한 캐시) — `tb_school*`은 원장 인증 후 프로필 오버라이드만 담당.
- **KD3-413에서 정적 조회(요약/상세/요금표) 구현 완료.** 이 서버는 `v0`를 만들지 않는다([`0012`](../adr/0012-신규-서버-v0-미제공-원칙.md)) — 유치원 도메인은 `v1`만 제공한다. 레거시 엔드포인트별 판정·이관 진척은 [`docs/inventory/api.md`](../inventory/api.md)(kindergarten 행)가 단일 기준이다. 지도/좌표 기반 동적 조회(map-view, near, autocomplete, filters/result)도 `v1`로 구현했다(§1-2).

## 0. 담당 데이터

| 테이블 | 비고 |
|---|---|
| `kindergartens` | 루트. `naver_place_id`가 **대외 식별자**다(내부 PK가 아니다 — `GET /api/v1/kindergartens/{id}/**`의 `{id}`가 받는 값). 원장 자체 등록(네이버 미등재) 유치원은 레거시 `manual_` 접두사 관례를 계승한다. `status`(ACTIVE/CLOSED) 컬럼은 있으나 크롤링 시딩은 항상 ACTIVE로 채운다 — 폐업 감지는 후속 재크롤링 작업. `address`는 도로명 주소만 저장한다(지번 주소는 저장하지 않음, V4). `address_detail`(상세 주소)은 nullable로 별도 저장 |
| `kindergarten_categories` | 1:N, 업종(KINDERGARTEN/HOTEL 등). `summary`에서만 쓰인다 |
| `kindergarten_business_hours` | 1:N, 프로필별(DEFAULT/KINDERGARTEN/HOTEL 등 `name`으로 구분 — 실제로 나뉘어 관리되는 사례가 있어 유지). 브레이크타임·공휴일 휴무 컬럼은 없다 — 크롤링 원본에 그 개념 자체가 없다(§2 참고) |
| `kindergarten_links` | 1:N, `code`(INSTAGRAM/BLOG/HOMEPAGE/YOUTUBE 등)는 크롤링 값을 그대로 담는 열린 문자열 |
| `kindergarten_options` | 1:N, `option_group`(DOG_BREED/DOG_SERVICE/SAFETY_FACILITY/VISITOR_AMENITY, 우리가 정한 4분류 — enum)+`option_code`(크롤링 값, 열린 문자열). **`display_order` 컬럼 없음** — 그룹 내 노출 순서가 유치원마다 달라지는 데이터가 아니라고 판단해 뺐다. 순서가 필요해지면 애플리케이션 레벨 고정 매핑으로 처리한다 |
| `kindergarten_price_images` | 1:N, 크롤링 원본은 `info_new.json`의 `menu_image_s3_keys` |
| `kindergarten_menus` | 1:N, 크롤링 원본은 `price_and_product.json`(kindergarten_id로 join) |
| ~~`kindergarten_gallery_images`~~ | **스키마에 없음** — 레거시 `main/{id}`의 `banner`는 `[thumbnail_s3_key] + menu_image_s3_keys`를 이어붙인 것이라(레거시 `KindergartenMapper` 확인), 별도 갤러리 테이블이 필요 없다 |
| ~~`kindergarten_avg_prices`~~ | **스키마에 없음** — `avg_price_per_time.json`은 `summary`/`detail`/`pricing` 어디에도 안 쓰이고 필터용 태그 생성에만 쓰이는 것으로 보인다(확신도 중간). map-view 등 후속 작업에서 실제로 필요해지면 추가한다 |

시딩 대상 JSON은 `info_new.json` + `price_and_product.json` 둘뿐이다. `product_pricing.json`은 `comparison` 도메인 소관이고, 자치구별 원본 파일(`dobonggu.json` 등 25개)·`info_and_review.json`은 어떤 코드에서도 읽지 않는 것으로 보여(미검증) 시딩 대상에서 제외했다.

## 1. 이 서버가 제공하는 API

| 경로 | 설명 |
|---|---|
| `GET /api/v1/kindergartens/{id}/summary` | 유치원 요약(상단 고정 헤더용) — 이름·카테고리·주소·영업상태·최저가·거리·리뷰수·태그·배너 |
| `GET /api/v1/kindergartens/{id}/detail` | 유치원 상세("기본정보" 탭) — 주소·좌표·영업시간·견종/서비스/시설 태그·SNS 링크 |
| `GET /api/v1/kindergartens/{id}/pricing` | 요금표("요금" 탭) — 상품유형·카테고리별 상품·가격표 이미지 |
| `GET /api/v1/kindergartens/comparisons?ids=A&ids=B&lat=&lng=` | 유치원 비교("비교하기") — 정확히 2곳의 요금 집계·서비스 태그·영업시간·거리를 나란히 반환([`KD3-469`](../work/KD3-469-kindergarten-comparison.md)) |

| `GET /api/v1/kindergartens/map?refPoint=&bounds=&distance=&query=&filters=&region=&page=&size=` | 지도 목록. 범위·필터·페이지를 DB에서 처리하고 화면에 보이는 행만 조립한다 |
| `GET /api/v1/kindergartens/map/aggregations?…&zoomLevel=` | 줌 10 이하는 시도, 13 이하는 시군구 단위 개수 |
| `GET /api/v1/kindergartens/count?…` | 조건에 맞는 유치원 수 |
| `GET /api/v1/kindergartens/{id}/nearby?lat=&lng=` | 3km 안의 다른 유치원 최대 10곳. 로그인하면 북마크 여부 포함 |
| `GET /api/v1/kindergartens/autocomplete?query=&coord=` | 지역·필터 제안과 이름이 일치하는 유치원 |

`{id}`는 `kindergartens.naver_place_id`(§0)다. 아직 없는 것과 그 판정 근거는 [`docs/inventory/api.md`](../inventory/api.md)(kindergarten 행)에서 관리한다 — 여기서 다시 나열하지 않는다.

### 1-1. 비교(`comparisons`) 상세

- **비로그인 허용** — `SecurityConfig.PUBLIC_ENDPOINTS`. 로그인 시 `@AuthenticationPrincipal`(UserCode)로 저장 주소를 거리 기준점에 쓴다.
- **요금(`pricing`)은 `kindergarten_menus`에서 재계산한다.** 레거시는 크롤러가 만든 `product_pricing.json`을 Redis에 얹어 썼는데, 이 파일도 `avg_price_per_time.json`도 이미 시딩된 `price_and_product.json`보다 낡은 크롤이다(394개 그룹 중 82%만 `round(mean(hourly_price))`와 일치, 나머지는 레거시가 더 큼, 크롤러 공식은 저장소에 없음). `KindergartenPricingComparisonCalculator`가 `serviceType`별 `price` 최저/최고와 요금정책(`COUNT_TICKET`/`MONTHLY_TICKET`)별 `round(mean(hourlyPrice))`를 계산한다. 값이 레거시와 달라도 프론트는 비교·포맷팅에만 써서 영향 없다.
- **`travelTimes`** — 도보·자동차·대중교통 소요시간, 초 단위 `number`([`KD3-499`](../work/KD3-499-comparison-travel-time.md)). 레거시는 필드명이 `transitTimes`였고 값도 `"2시간 49분"` 문자열이었다 — 프론트 수정 필요(키 이름·값 포맷 둘 다). "transit time"은 업계에서 보통 대중교통만 가리키는 좁은 용어라 `TransportationType.TRANSIT`(대중교통) enum 값과 헷갈려 `travelTimes`로 통일했다. 3종 모두 TMAP API(대중교통도 `POST /transit/routes`, 레거시 네이버 비공식 endpoint는 쓰지 않는다)로 조회하고 Redis에 격자 해시 키로 캐싱한다(TTL 7일). 실패한 교통수단만 `time: null`로 내려간다 — 비교 자체는 계속 동작한다. TMAP API 키는 아직 미발급이라 실제 TMAP 응답 검증은 후속(사람 몫).
- **거리 기준점(`referencePoint`)** — `lat`+`lng` 쿼리가 오면 `OTHER` 하나, 없고 로그인했으면 저장 주소별(`HOME` 먼저), 둘 다 없으면 `distance: []`.
- **`serviceType` 응답 필드** — 레거시는 `productType`이었다. 도메인·DTO 필드명 일치 규칙([`code-style.md`](../conventions/code-style.md) §3)에 따라 `serviceType`으로 통일했다. 프론트 수정 필요.
- **`operatingSchedule`** — 레거시 `weekdayHours`/`weekendHours` 문자열(`"09:00~20:00"`)을 `weekday`/`weekend` `{open, close}` 구조로 바꿨다(`detail`의 `BusinessHours`와 동일, `LocalTime` → `"09:00"`). 프론트 수정 필요. `businessHours` 프로필은 `name == "DEFAULT"` 우선, 없으면 첫 번째.
- **비교 히스토리 저장** — 로그인 상태로 비교하면 이력이 저장된다(레거시의 GET 부수효과). 이 컨트롤러가 `KindergartensComparedEvent`를 발행하고 `comparison` 도메인이 받아 처리한다 — kindergarten은 `comparison`에 컴파일 의존하지 않는다. 조회·삭제와 스키마는 [`comparison.md`](comparison.md)([`KD3-496`](../work/KD3-496-comparison-history.md)).

### 1-2. 지도·검색 API 상세

### 방향

- 좌표 범위·필터 태그·지역·이름 검색·페이지를 SQL에서 처리한다.
- 화면에 보이는 행만 자식 테이블 5개를 `IN` 조회로 조립한다.
- 영업시간 판정이 필요한 태그(영업중·주말·이른 등원·늦은 하원)만 후보의 영업시간을 읽어 애플리케이션에서 거른다.
- 검색용 컬럼(`V18`)은 시딩 때 계산한다.

### V1 응답 대조

2026-12-28, 로컬에서 V1(`origin/main`)과 이 브랜치를 같은 크롤링 데이터 504곳(지도 노출 351곳)으로 띄워 비교했다.

일치:

- 목록 ID·순서·개수: 범위, 거리, 시도, 이름 정확 일치, 구, 시도+구, 동, 초성, 부분 일치, 서비스·견종·시설 필터
- 집계: 7개 조건 × 줌 3단계
- 근처: 40곳
- 자동완성: 14개 검색어 중 13개

의도했거나 데이터에서 오는 차이:

| 항목 | V1 | v1 API | 원인 |
|---|---|---|---|
| `roadAddress` | 지번 주소 | 도로명 주소 | V1 매퍼 버그(§2) |
| `serviceTags`의 요금 태그, `MONTHLY_TICKET` 필터 | 153곳 | 101곳 | V1이 쓰는 `avg_price_per_time.json`에는 평균가 0인 빈 항목이 있다. 지도 노출 유치원 중 V1에만 잡히는 69곳은 전부 0이고 메뉴에 정기권이 없다. `MEMBERSHIP`도 121곳 중 117곳이 같다. v1 API는 메뉴가 있는 곳만 잡는다 |
| `serviceTags`의 `VALET` | 두 번 | 한 번 | 중복 제거 |
| 영업 조건의 기준 시간 | 대표 시간이 휴무면 카페·놀이터 등 다른 서비스 시간을 사용 | 대표 시간만 사용 | 유치원은 쉬는데 다른 서비스가 열려 "주말 영업"에 잡히던 문제. 대표 시간은 `DEFAULT`·`기본`·`KINDERGARTEN`·`DAYCARE` 순이며 요약 API와 같은 규칙 |
| `휴업중` 표기 | 영업중으로 판정 | 영업시간 정보 없음 | 영업 조건 필터에서 제외 |
| 한글 휴무일 표기 | 무시 | 휴무로 인식 | |
| `OPEN_HOLIDAY`, 전문가 태그 | - | 일치 없음 | 해당 데이터 없음 |

앱 데이터가 없어 고정값인 필드: `reviewCount` 0, `rating` null, `verified` false, 등원 여부 false. `rank=REVIEW`는 거리순과 같다. `size`는 최대 100이다.

대조 중 발견해 고친 것: 동 단위 컬럼이 시딩되지 않던 문제, `ctg`·영업시간 순서, 가격 0원이 최저가가 되던 문제(`summary` API에도 적용), 자정 마감 `24:00` 표기, 빈 전화번호 표기.

### 검증

- `./gradlew test ktlintCheck`: 401개 통과
- 지도 API 통합 테스트는 MySQL 8.0 Testcontainers, 시딩 테스트는 504곳 전체

### 남은 일

- `월(6/1)`처럼 날짜가 붙은 휴무는 지금 매주 휴무로 읽는다(1곳)
- `DEFAULT`와 `KINDERGARTEN` 시간이 다른 7곳은 `DEFAULT`를 쓴다
- 공휴일 영업·전문가 태그는 원본 데이터가 없어 결과가 항상 0이다
- dev 서버 규모별 성능 비교
- 프론트 `v1` 전환

## 2. 레거시에서 발견해 `v1`에서 고친 버그 (로컬 응답 대조 시 참고)

레거시 코드를 추적하며 발견한 버그들이다. 응답 **내용**이 레거시와 기능적으로 같은지 확인할 때(`003-migration.md` §4 "KEEP API 로컬 응답 대조") 아래 차이는 의도된 수정이지 대조 실패가 아니다.

| 항목 | 레거시 동작 | `v1`에서 고친 점 |
|---|---|---|
| `roadAddress` 필드 (summary, detail 둘 다) | 이름과 달리 실제로는 `address`(지번 주소) 값이 들어간다 — 레거시 `KindergartenMapper`가 `dto.getAddress()`를 그대로 넣는 버그 | 지번 주소는 아예 저장하지 않는다. `address`(도로명 주소)만 저장하고, 상세 주소는 `addressDetail`(nullable)로 분리한다 |
| `operationStatus` (summary) | `businessStatus.title`이 "영업중"일 때만 `OPEN`, 그 외(휴무 포함)는 전부 `CLOSED` — `OperationStatusParser.parseOperationInfo`가 HOLIDAY를 구분하지 않는 버그 | 휴무일엔 `HOLIDAY`를 명시적으로 구분한다 |
| `detail`의 `operationTimes[].weekday/weekend[].breakTime` | 실제로는 마감 시각이 들어간다 — "open~close" 문자열을 "~" 기준으로 쪼개 두 번째 조각을 `breakTime`으로 넣는 버그(크롤링 데이터엔 브레이크타임 개념 자체가 없다) | `breakTime` 필드를 아예 뺐다 |

**아직 안 고친(그대로 남은) 근사치 — 후속 확인 필요:**

| 항목 | 내용 |
|---|---|
| `lastUpdatedAt`류 | 크롤링 원본에 타임스탬프 필드가 없어 고정 문구("정보 없음")를 반환한다. 원장 편집 이력이 생기면 실제 값으로 교체 필요(이번 범위 밖) |
| `pricing`의 `count` 필드 | 레거시가 내부 `Menu` 객체의 `totalTime`/`count` 조합으로 만드는데 정확한 원본 필드 대응을 확인하지 못해, 크롤링 원본 `unit_str`을 그대로 쓴다(근사치) |
| not-found 시 status code | 레거시 `KindergartenNotFoundException`은 전용 핸들러가 없어 500으로 응답한다(`GlobalControllerAdvice`의 catch-all). 신규 서버는 `CommonErrorCode.RESOURCE_NOT_FOUND`(404)로 교정했다 — 프론트가 이 케이스를 분기하는지 확인 필요 |
| `serviceTags` (summary) | 4개 옵션 그룹(견종/서비스/안전시설/편의시설) 코드를 합친 목록이다. 레거시의 `OPEN_NOW`/가격정책 파생 태그(영업중 여부, 횟수권/정기권/멤버십 보유 여부)는 포함하지 않는다 |

## 3. 검증 상태

- 단위/통합 테스트(도메인 로직, 매퍼, 서비스, ArchUnit), ktlint: 통과.
- **로컬 HTTP 응답 대조(레거시 `v0` vs 신규 `v1`)는 완료하지 못함** — 로컬 실행 환경 이슈(공용 MySQL 컨테이너의 Flyway 체크섬이 다른 워크트리 상태와 어긋남, JWT 시크릿 등 인증 도메인 설정 필요)로 실제 서버 기동 검증이 막혔다. 사람이 별도로 수행해야 한다(`003-migration.md` §4 "KEEP API 로컬 응답 대조" 절차 — 경로가 아니라 응답 내용만 대조).
- 시딩 데이터 검증(JSON 원본 대비 DB row count, 샘플 비교)도 같은 이유로 미완료.
- `v1` 3개 API의 Notion 명세 페이지 등록은 미착수(사람 몫).

## 4. 후속 결정 사항

- `epic/KD3-272-kindergarten-schema` 브랜치를 이 도메인의 다음 하위 작업(map-view 등)도 계속 태울지는 그 작업 착수 시점에 정한다.
- 유치원 폐업 감지·처리, `kindergarten_avg_prices` 필요 여부는 map-view/재크롤링 후속 작업에서 재확인한다.
- Notion API 명세에 `v1` 3개 페이지 신규 등록(사람 몫, §3 참고).
- `map-view`/`filters/result` 등 후속 작업도 착수 시 이 서버엔 `v1`(또는 그에 준하는 신규 버전)만 만든다([`0012`](../adr/0012-신규-서버-v0-미제공-원칙.md)) — 매번 다시 논의할 필요 없음.
- **프론트에 전달 필요 — SNS 링크(홈페이지/인스타그램/유튜브)를 한 유치원이 여러 개 가질 수 있다**: 실제 크롤링 데이터 435건 중 19건이 같은 종류(예: INSTAGRAM)의 링크를 2개씩 갖고 있다(서로 다른 URL — 계정을 두 개 운영). `kindergarten_links` 테이블·도메인 모델은 이미 유치원당 링크를 여러 개 담을 수 있게 돼 있지만(`V7`에서 `UNIQUE(kindergarten_id, code)`를 `(kindergarten_id, code, url)`로 완화), `daeng_v2_front`가 `homepageUrl`/`instagramUrl`/`youtubeUrl`을 화면·원장 편집 폼·타입 정의 어디서나 단일 문자열로만 다뤄서, API 응답(`linkOf()`)도 지금은 code당 첫 값만 반환한다. 프론트가 여러 개를 보여줄 UI를 만들면 그때 응답을 배열로 바꾼다 — 프론트 확인·논의 필요(사람 몫).
