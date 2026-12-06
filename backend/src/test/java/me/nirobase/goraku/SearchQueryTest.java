package me.nirobase.goraku;

import jakarta.persistence.EntityManager;
import me.nirobase.goraku.machine.Category;
import me.nirobase.goraku.machine.Machine;
import me.nirobase.goraku.store.NetworkType;
import me.nirobase.goraku.store.Store;
import me.nirobase.goraku.store.StoreMachine;
import me.nirobase.goraku.store.StoreSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 3단계 검색: 정규화·초성·순위·기계 필터(하위 기계)·내 주변, 자동완성, 기계·지역 페이지, sitemap.
 * <pre>
 * 기계: 리듬 시리즈(parent 없음) > 비트 스톰(영문 Beat Storm) / 격투왕(독립) / 고아 기계(가게 없음)
 * S1 비트 스톰 오락실  서울/강남구   (37.50, 127.03)  기계: 리듬 시리즈
 * S2 별빛 아케이드     서울/마포구   (37.55, 126.92)  주소에 "비트", 기계 없음
 * S3 고래 오락실       서울/강남구   좌표 "abc"        기계: 비트 스톰
 * S4 다람쥐 게임장     경기남부/수원시 (37.26, 127.03) 기계: 격투왕
 * S5 비트 폐업점       서울/강남구   폐업
 * </pre>
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class SearchQueryTest {
    static final String SITE = "https://goraku.nirobase.me";

    @Autowired EntityManager em;
    @Autowired StoreSearchRepository repository;
    @Autowired MockMvc mockMvc;
    @Autowired CacheManager cacheManager;

    Machine series, beat, fight, orphan;
    Store s1, s2, s3, s4, s5;

    @BeforeEach
    void init() {
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
        series = machine("리듬 시리즈", "리듬", "Rhythm Series", null);
        beat = machine("비트 스톰", "비스", "Beat Storm", series);
        fight = machine("격투왕", "격왕", "Fight King", null);
        orphan = machine("고아 기계", null, null, null);
        s1 = store("서울", "강남구", "비트 스톰 오락실", "서울 강남구 가짜로 1", true, "37.50", "127.03");
        s2 = store("서울", "마포구", "별빛 아케이드", "서울 마포구 비트로 2", true, "37.55", "126.92");
        s3 = store("서울", "강남구", "고래 오락실", "서울 강남구 가짜로 3", true, "abc", "127.03");
        s4 = store("경기남부", "수원시", "다람쥐 게임장", "경기남부 수원시 가짜로 4", true, "37.26", "127.03");
        s5 = store("서울", "강남구", "비트 폐업점", "서울 강남구 가짜로 5", false, "37.5", "127.0");
        link(s1, series);
        link(s3, beat);
        link(s4, fight);
        em.flush();
        em.clear();
    }

    private Machine machine(String ko, String shortName, String en, Machine parent) {
        Machine m = new Machine(null, ko, shortName, en, Category.RHYTHM, null, null, new ArrayList<>(), parent, new HashSet<>());
        em.persist(m);
        return m;
    }

    private Store store(String c1, String c2, String name, String address, boolean op, String lat, String lng) {
        Store s = new Store(null, c1, c2, name, address, null, op, lat, lng, null, null, null, null,
                new NetworkType(true, false, false, false, false), new ArrayList<>());
        em.persist(s);
        return s;
    }

    private void link(Store s, Machine m) {
        em.persist(new StoreMachine(null, m, s, 1, null));
    }

    private List<String> names(String keyword, Long machineId, Double lat, Double lng, Boolean isOp) {
        Page<Store> page = repository.findByKeyword(PageRequest.of(0, 30), keyword, null, null,
                null, null, null, null, null, isOp, machineId, lat, lng);
        return page.getContent().stream().map(Store::getName).toList();
    }

    @Test
    void 저장하면_검색_칼럼과_숫자_좌표가_채워진다() {
        Store loaded = em.find(Store.class, s1.getId());
        assertThat(loaded.getSearchText()).isEqualTo("비트스톰오락실|서울강남구가짜로1|서울|강남구");
        assertThat(loaded.getSearchChosung()).isEqualTo("ㅂㅌㅅㅌㅇㄹㅅ|ㅅㅇㄱㄴㄱㄱㅉㄹ1|ㅅㅇ|ㄱㄴㄱ");
        assertThat(loaded.getLat()).isEqualTo(37.50);
        assertThat(loaded.getLng()).isEqualTo(127.03);
        assertThat(em.find(Store.class, s3.getId()).getLat()).isNull(); // "abc"
        assertThat(em.find(Machine.class, beat.getId()).getSearchText()).isEqualTo("비트스톰|비스|beatstorm");
        // 수정하면 다시 채운다
        loaded.updateChangeableData("서울", "강남구", "새 이름", "주소", null, true, "0", "0", null, null, null, null, null, null, null, null, null);
        em.flush();
        em.clear();
        Store reloaded = em.find(Store.class, s1.getId());
        assertThat(reloaded.getSearchText()).isEqualTo("새이름|주소|서울|강남구");
        assertThat(reloaded.getSearchChosung()).isEqualTo("ㅅㅇㄹ|ㅈㅅ|ㅅㅇ|ㄱㄴㄱ");
        assertThat(reloaded.getLat()).isNull(); // 한국 밖 좌표
        assertThat(reloaded.getLng()).isNull();
    }

    @Test
    void 순위는_이름_일치_기계_일치_주소_일치_순이고_폐업은_빠진다() {
        assertThat(names("비트", null, null, null, true)).containsExactly("비트 스톰 오락실", "고래 오락실", "별빛 아케이드");
        // 폐업 포함이면 이름 일치 두 개가 이름순: "비트 스톰 오락실" < "비트 폐업점"
        assertThat(names("비트", null, null, null, null)).containsExactly("비트 스톰 오락실", "비트 폐업점", "고래 오락실", "별빛 아케이드");
    }

    @Test
    void 대소문자_공백_기호를_무시하고_영문_기계_이름으로도_찾는다() {
        assertThat(names("BEAT-storm", null, null, null, true)).containsExactly("고래 오락실");
        assertThat(names("비트스톰", null, null, null, true)).containsExactly("비트 스톰 오락실", "고래 오락실");
    }

    @Test
    void 초성만_입력하면_초성_칼럼으로_찾고_순위는_같다() {
        assertThat(names("ㅂㅌ", null, null, null, true)).containsExactly("비트 스톰 오락실", "고래 오락실", "별빛 아케이드");
        assertThat(names("ㄷㄹㅈ", null, null, null, true)).containsExactly("다람쥐 게임장");
        assertThat(names("ㄱㅌㅇ", null, null, null, true)).containsExactly("다람쥐 게임장"); // 기계 격투왕
        assertThat(names("ㅋㅋ", null, null, null, true)).isEmpty();
    }

    @Test
    void 필드_경계를_가로지르는_검색어는_맞지_않는다() {
        store("서울", "마포구", "가실", "서울 경계로", true, null, null); // 이름+주소 = "가실서울경계로"
        em.flush();
        em.clear();
        assertThat(names("실서울", null, null, null, true)).isEmpty();
        assertThat(names("가실", null, null, null, true)).containsExactly("가실");
        assertThat(names("서울경계", null, null, null, true)).containsExactly("가실");
    }

    @Test
    void 키워드가_없으면_이름순이고_정규화하면_빈_키워드도_전체다() {
        List<String> all = List.of("고래 오락실", "다람쥐 게임장", "별빛 아케이드", "비트 스톰 오락실");
        assertThat(names(null, null, null, null, true)).containsExactlyElementsOf(all);
        assertThat(names(" !! ", null, null, null, true)).containsExactlyElementsOf(all);
    }

    @Test
    void 기계_필터는_그_기계와_하위_기계를_가진_가게다() {
        // 리듬 시리즈: S1 은 시리즈를 직접, S3 은 하위 기계(비트 스톰)를 가진다
        assertThat(names(null, series.getId(), null, null, true)).containsExactly("고래 오락실", "비트 스톰 오락실");
        assertThat(names(null, beat.getId(), null, null, true)).containsExactly("고래 오락실");
        assertThat(names(null, fight.getId(), null, null, true)).containsExactly("다람쥐 게임장");
        assertThat(names(null, orphan.getId(), null, null, true)).isEmpty();
        assertThat(names(null, 999_999L, null, null, true)).isEmpty();
        // 키워드와 함께
        assertThat(names("비트", series.getId(), null, null, true)).containsExactly("비트 스톰 오락실", "고래 오락실");
    }

    @Test
    void 내_주변은_가까운_순이고_좌표_없는_가게는_뒤로_간다() {
        // 기준 (37.50, 127.03): S1 0km, S2 약 11km, S4 약 27km, S3 은 좌표 없음
        assertThat(names(null, null, 37.50, 127.03, true))
                .containsExactly("비트 스톰 오락실", "별빛 아케이드", "다람쥐 게임장", "고래 오락실");
        // 수원 쪽에서 보면 S4 가 맨 앞
        assertThat(names(null, null, 37.26, 127.03, true))
                .containsExactly("다람쥐 게임장", "비트 스톰 오락실", "별빛 아케이드", "고래 오락실");
    }

    @Test
    void 범위를_벗어난_위도_경도는_무시하고_이름순으로_돌아간다() {
        List<String> byName = List.of("고래 오락실", "다람쥐 게임장", "별빛 아케이드", "비트 스톰 오락실");
        assertThat(names(null, null, 95.0, 127.03, true)).containsExactlyElementsOf(byName);
        assertThat(names(null, null, 37.5, 181.0, true)).containsExactlyElementsOf(byName);
        assertThat(names(null, null, Double.NaN, 127.0, true)).containsExactlyElementsOf(byName);
    }

    // ---------- 화면 ----------

    private String body(String url) throws Exception {
        return mockMvc.perform(get(url)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static void assertInOrder(String html, String... names) {
        int last = -1;
        for (String n : names) {
            int at = html.indexOf(n);
            assertThat(at).as(n).isGreaterThan(last);
            last = at;
        }
    }

    @Test
    void 검색_화면은_초성_기계_필터_내주변_쿼리를_처리한다() throws Exception {
        assertInOrder(body("/search?q=ㅂㅌ"), "비트 스톰 오락실", "고래 오락실", "별빛 아케이드");
        String machinePage = body("/search?machine=" + series.getId());
        assertThat(machinePage).contains("검색결과 <span>2</span>건", "name=\"machine\" value=\"" + series.getId() + "\"");
        assertInOrder(body("/search?sort=near&lat=37.50&lng=127.03"), "비트 스톰 오락실", "별빛 아케이드", "다람쥐 게임장", "고래 오락실");
        assertThat(body("/search?sort=near&lat=37.50&lng=127.03")).contains("name=\"sort\" value=\"near\"", "name=\"lat\" value=\"37.5\"");
        // 잘못된 좌표는 무시(이름순, 숨은 입력 없음)
        String invalid = body("/search?sort=near&lat=abc&lng=127.03");
        assertInOrder(invalid, "고래 오락실", "다람쥐 게임장", "별빛 아케이드", "비트 스톰 오락실");
        assertThat(invalid).doesNotContain("name=\"sort\" value=\"near\"");
        assertThat(body("/search?sort=near&lat=95&lng=127")).doesNotContain("name=\"sort\" value=\"near\"");
        // 잘못된 기계 id 는 무시
        assertThat(body("/search?machine=abc")).contains("검색결과 <span>4</span>건");
    }

    @Test
    void 기계_페이지는_그_기계가_있는_가게를_보여_주고_없는_기계는_404다() throws Exception {
        String html = body("/machine/" + series.getId());
        assertThat(html).contains("<title>리듬 시리즈 | Goraku</title>", "검색결과 <span>2</span>건",
                "비트 스톰 오락실", "고래 오락실", "index,follow",
                "<link rel=\"canonical\" href=\"" + SITE + "/machine/" + series.getId() + "\">")
                .doesNotContain("다람쥐 게임장");
        assertThat(body("/machine/" + orphan.getId())).contains("검색결과 <span>0</span>건", "noindex,nofollow");
        mockMvc.perform(get("/machine/99999999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/machine/abc")).andExpect(status().isNotFound());
        // 필터를 더하면 색인하지 않는다
        assertThat(body("/machine/" + series.getId() + "?closed=1")).contains("noindex,nofollow");
    }

    @Test
    void 지역_페이지는_시도_구군_단위로_보여_주고_없는_지역은_404다() throws Exception {
        String seoul = body("/region/서울");
        assertThat(seoul).contains("<title>서울 | Goraku</title>", "검색결과 <span>3</span>건", "name=\"city1\" value=\"서울\" checked",
                "<link rel=\"canonical\" href=\"" + SITE + "/region/%EC%84%9C%EC%9A%B8\">")
                .doesNotContain("다람쥐 게임장");
        String gu = body("/region/서울/강남구");
        assertThat(gu).contains("<title>서울 강남구 | Goraku</title>", "검색결과 <span>2</span>건", "비트 스톰 오락실", "고래 오락실")
                .doesNotContain("별빛 아케이드");
        assertThat(body("/region/경기남부/수원시")).contains("다람쥐 게임장");
        // 결과가 없으면(필터로 비어도) 색인하지 않는다
        assertThat(body("/region/서울/강남구?card=Z&q=없는검색어")).contains("검색결과 <span>0</span>건", "noindex,nofollow");
        mockMvc.perform(get("/region/부산")).andExpect(status().isNotFound());
        mockMvc.perform(get("/region/서울/없는구")).andExpect(status().isNotFound());
    }

    @Test
    void 지역_페이지_쪽_이동_링크는_경로를_유지한다() throws Exception {
        for (int i = 0; i < 61; i++) {
            store("서울", "마포구", "페이징 가게 " + i, "주소", true, null, null);
        }
        em.flush();
        em.clear();
        assertThat(body("/region/서울/마포구")).contains("href=\"/region/%EC%84%9C%EC%9A%B8/%EB%A7%88%ED%8F%AC%EA%B5%AC?page=2\"");
    }

    @Test
    void sitemap은_지역과_가게가_있는_기계를_담는다() throws Exception {
        String xml = body("/sitemap.xml");
        assertThat(xml).contains(
                "<loc>" + SITE + "/region/%EC%84%9C%EC%9A%B8</loc>",
                "<loc>" + SITE + "/region/%EC%84%9C%EC%9A%B8/%EA%B0%95%EB%82%A8%EA%B5%AC</loc>",
                "<loc>" + SITE + "/region/%EA%B2%BD%EA%B8%B0%EB%82%A8%EB%B6%80</loc>",
                "<loc>" + SITE + "/region/%EA%B2%BD%EA%B8%B0%EB%82%A8%EB%B6%80/%EC%88%98%EC%9B%90%EC%8B%9C</loc>",
                "<loc>" + SITE + "/machine/" + series.getId() + "</loc>", // 하위 기계만 설치된 시리즈 포함
                "<loc>" + SITE + "/machine/" + beat.getId() + "</loc>",
                "<loc>" + SITE + "/machine/" + fight.getId() + "</loc>");
        assertThat(xml).doesNotContain("/machine/" + orphan.getId() + "<");
        assertThat(xml).doesNotContain("/region//").doesNotContain("/region/%EC%84%9C%EC%9A%B8/<");
        assertThat(xml.split("/region/%EC%84%9C%EC%9A%B8</loc>", -1).length - 1).isEqualTo(1); // 시/도는 한 번만
    }

    @Test
    void 폐업_가게만_있는_기계와_지역은_sitemap에서_빠지고_지역_페이지는_404다() throws Exception {
        Machine closedOnly = machine("폐업 전용 기계", null, null, null);
        Store closed = store("부산", "해운대구", "부산 폐업점", "부산 해운대구", false, null, null);
        store("서울", "", "구군 없음", "주소", true, null, null);
        link(closed, closedOnly);
        em.flush();
        em.clear();
        String xml = body("/sitemap.xml");
        assertThat(xml).doesNotContain("/machine/" + closedOnly.getId() + "<")
                .doesNotContain("%EB%B6%80%EC%82%B0");
        mockMvc.perform(get("/region/부산")).andExpect(status().isNotFound());
        mockMvc.perform(get("/region/부산/해운대구")).andExpect(status().isNotFound());
    }

    // ---------- 자동완성 ----------

    @Test
    void 자동완성은_후보가_많아도_이름_일치를_자르지_않는다() throws Exception {
        for (int i = 0; i < 250; i++) {
            store("서울", "마포구", "가가 가게 " + i, "경계 zz킹로", true, null, null); // 주소에만 일치, 이름순으로 앞
        }
        store("서울", "마포구", "쿠쿠 zz킹", "주소", true, null, null); // 이름 일치, 이름순으로 맨 뒤
        em.flush();
        em.clear();
        mockMvc.perform(get("/api/v1/suggest").param("q", "ZZ킹"))
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].label").value("쿠쿠 zz킹"));
    }

    @Test
    void 자동완성은_순위대로_type_id_label_sub를_낸다() throws Exception {
        mockMvc.perform(get("/api/v1/suggest").param("q", "비트"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].type").value("store"))
                .andExpect(jsonPath("$[0].id").value(s1.getId()))
                .andExpect(jsonPath("$[0].label").value("비트 스톰 오락실"))
                .andExpect(jsonPath("$[0].sub").value("서울 강남구 가짜로 1"))
                .andExpect(jsonPath("$[1].type").value("machine"))
                .andExpect(jsonPath("$[1].id").value(beat.getId()))
                .andExpect(jsonPath("$[1].label").value("비트 스톰"))
                .andExpect(jsonPath("$[1].sub").value("Beat Storm"))
                .andExpect(jsonPath("$[2].type").value("store"))
                .andExpect(jsonPath("$[2].label").value("별빛 아케이드")); // 주소에만 일치
        // 초성, 폐업 가게는 나오지 않는다
        mockMvc.perform(get("/api/v1/suggest").param("q", "ㅂㅌ"))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].label").value("비트 스톰 오락실"));
        // 영문 이름이 없는 기계는 sub 가 약칭, 둘 다 없으면 null
        mockMvc.perform(get("/api/v1/suggest").param("q", "격투"))
                .andExpect(jsonPath("$[0].type").value("machine"))
                .andExpect(jsonPath("$[0].sub").value("Fight King"));
        mockMvc.perform(get("/api/v1/suggest").param("q", "고아"))
                .andExpect(jsonPath("$[0].sub").doesNotExist());
    }

    @Test
    void 자동완성은_최대_10개이고_빈_검색어_긴_검색어는_빈_배열이다() throws Exception {
        for (int i = 0; i < 15; i++) {
            store("서울", "마포구", "가나다 가게 " + i, "주소", true, null, null);
        }
        em.flush();
        em.clear();
        mockMvc.perform(get("/api/v1/suggest").param("q", "가나다")).andExpect(jsonPath("$", hasSize(10)));
        mockMvc.perform(get("/api/v1/suggest")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/v1/suggest").param("q", "  ")).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/v1/suggest").param("q", "!!")).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/v1/suggest").param("q", "가".repeat(51))).andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(get("/api/v1/suggest").param("q", "가".repeat(50))).andExpect(status().isOk());
    }
}
