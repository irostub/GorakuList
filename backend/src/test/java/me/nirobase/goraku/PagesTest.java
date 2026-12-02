package me.nirobase.goraku;

import jakarta.persistence.EntityManager;
import me.nirobase.goraku.cs.discord.DiscordService;
import me.nirobase.goraku.store.NetworkType;
import me.nirobase.goraku.store.Store;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Thymeleaf 화면(SSR): 페이지별 200과 메타, 검색 필터·페이지, 404, sitemap/robots, 이스케이프. */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class PagesTest {
    static final String SITE = "https://goraku.nirobase.me";

    @Autowired MockMvc mockMvc;
    @Autowired EntityManager em;
    @Autowired CacheManager cacheManager;
    @MockitoBean DiscordService discordService;

    TestFixtures f;

    @BeforeEach
    void init() {
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
        f = TestFixtures.persist(em);
    }

    String body(String url) throws Exception {
        return mockMvc.perform(get(url)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void 홈은_검색_폼과_메타를_가진다() throws Exception {
        String html = body("/");
        assertThat(html).contains("<title>Goraku :: 한국 오락실 리스트</title>",
                "<link rel=\"canonical\" href=\"" + SITE + "/\">",
                "property=\"og:title\" content=\"Goraku :: 한국 오락실 리스트\"",
                "원하는 오락실 게임을 검색하세요", "action=\"/search\"", "name=\"q\"",
                "현재 지역은", "이용약관", "개인정보처리방침");
    }

    @Test
    void 약관_cs_페이지는_200이고_noindex다() throws Exception {
        assertThat(body("/policies/privacy")).contains("<title>개인정보취급방침 | Goraku</title>", "제8조(개인정보 보호책임자)", "noindex,nofollow");
        assertThat(body("/policies/toc")).contains("<title>이용 약관 | Goraku</title>", "제9조(면책조항)", "noindex,nofollow");
        assertThat(body("/cs")).contains("<title>문의 | Goraku</title>", "enctype=\"multipart/form-data\"", "name=\"cstype\"", "name=\"image\"");
    }

    @Test
    void 검색은_이름_필터_페이지를_쿼리로_처리한다() throws Exception {
        // 영업 중만(기본): A, B, D
        String all = body("/search");
        assertThat(all).contains("<title>검색 | Goraku</title>", "검색결과 <span>3</span>건",
                "테스트 오락실 A", "테스트 오락실 B", "테스트 오락실 D").doesNotContain("테스트 오락실 C");
        // 폐업 포함
        assertThat(body("/search?closed=1")).contains("검색결과 <span>4</span>건", "테스트 오락실 C");
        // 지역
        String gu = body("/search?city1=서울&city2=샘플구");
        assertThat(gu).contains("검색결과 <span>1</span>건", "테스트 오락실 B").doesNotContain("테스트 오락실 A");
        // 카드(K는 A와 카드 정보 없는 D가 걸린다: 예전 쿼리 동작)
        String k = body("/search?card=K");
        assertThat(k).contains("테스트 오락실 A").doesNotContain("테스트 오락실 B");
        // 이름 검색, 입력값이 폼에 유지된다
        String q = body("/search?q=오락실 B");
        assertThat(q).contains("검색결과 <span>1</span>건", "value=\"오락실 B\"");
        // 값이 이상해도 200
        assertThat(body("/search?page=abc&card=Z&city1=" + "가".repeat(300))).contains("검색결과");
    }

    @Test
    void 기계_이름으로도_찾고_결과가_없으면_안내한다() throws Exception {
        assertThat(body("/search?q=테스트 격투 1")).contains("테스트 오락실 B").doesNotContain("테스트 오락실 A");
        assertThat(body("/search?q=없는검색어")).contains("검색결과 <span>0</span>건", "데이터가 없습니다.");
    }

    @Test
    void 페이지_링크는_필터를_유지하고_범위를_보정한다() throws Exception {
        for (int i = 0; i < 65; i++) {
            em.persist(new Store(null, "서울", "테스트구", "페이징 가게 " + i, "주소", null, true, null, null,
                    null, null, null, null, new NetworkType(true, false, false, false, false), new ArrayList<>()));
        }
        em.flush();
        em.clear();
        String p1 = body("/search?q=페이징&card=K");
        assertThat(p1).contains("검색결과 <span>65</span>건", "href=\"/search?q=%ED%8E%98%EC%9D%B4%EC%A7%95&amp;card=K&amp;page=2\"");
        assertThat(p1.split("class=\"store-item\"", -1).length - 1).isEqualTo(60);
        String p2 = body("/search?q=페이징&card=K&page=2");
        assertThat(p2.split("class=\"store-item\"", -1).length - 1).isEqualTo(5);
        // 범위를 넘으면 마지막 쪽, 0이나 음수는 첫 쪽
        assertThat(body("/search?q=페이징&card=K&page=99").split("class=\"store-item\"", -1).length - 1).isEqualTo(5);
        assertThat(body("/search?q=페이징&card=K&page=-3").split("class=\"store-item\"", -1).length - 1).isEqualTo(60);
    }

    @Test
    void 필터는_JS_없이_폼_GET으로_제출된다() throws Exception {
        String html = body("/search?city1=서울&card=K&card=T&closed=1");
        assertThat(html).contains("method=\"get\"", "action=\"/search\"",
                "name=\"city1\" value=\"서울\" checked", "name=\"card\" value=\"K\" checked", "name=\"card\" value=\"T\" checked",
                "name=\"closed\" value=\"1\" checked", "<b>서울 전체</b>", "<b>K, T</b>", "<b>포함</b>");
    }

    @Test
    void 옛_상세검색_주소는_쿼리를_유지해_search로_간다() throws Exception {
        mockMvc.perform(get("/detail-search?city1=서울&card=K"))
                .andExpect(status().isMovedPermanently())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/search?")));
        mockMvc.perform(get("/detail-search")).andExpect(redirectedUrl("/search"));
    }

    @Test
    void 가게_상세는_메타_OG_JSONLD_카카오맵_링크를_낸다() throws Exception {
        String html = body("/store/" + f.a.getId());
        assertThat(html).contains("<title>테스트 오락실 A | Goraku</title>",
                "<link rel=\"canonical\" href=\"" + SITE + "/store/" + f.a.getId() + "\">",
                "property=\"og:title\" content=\"테스트 오락실 A | Goraku\"",
                "content=\"테스트 주소\"", "index,follow",
                "href=\"https://map.kakao.com/link/to/%ED%85%8C%EC%8A%A4%ED%8A%B8%20%EC%98%A4%EB%9D%BD%EC%8B%A4%20A,37.5000,127.0000\"",
                "application/ld+json", "\"@type\":\"EntertainmentBusiness\"", "\"latitude\":37.5",
                "Games", "리듬1", "<span>3</span> 대");
    }

    @Test
    void 없는_가게는_404_페이지다() throws Exception {
        mockMvc.perform(get("/store/99999999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/store/abc")).andExpect(status().isNotFound());
        String html = mockMvc.perform(get("/store/99999999")).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("404", "noindex,nofollow");
    }

    @Test
    void 좌표가_없으면_JSONLD에_geo가_없고_지도_링크도_없다() throws Exception {
        String html = body("/store/" + f.d.getId());
        assertThat(html).contains("EntertainmentBusiness").doesNotContain("GeoCoordinates", "map.kakao.com");
    }

    @Test
    void sitemap은_홈과_모든_가게를_담고_robots는_sitemap을_가리킨다() throws Exception {
        String xml = body("/sitemap.xml");
        assertThat(xml).contains("<loc>" + SITE + "/</loc>",
                "<loc>" + SITE + "/store/" + f.a.getId() + "</loc>",
                "<loc>" + SITE + "/store/" + f.c.getId() + "</loc>"); // 폐업 가게도 포함
        assertThat(body("/robots.txt")).contains("User-agent: *", "Allow: /", "Disallow: /api/", "Sitemap: " + SITE + "/sitemap.xml");
    }

    @Test
    void 가게_이름과_JSONLD의_스크립트는_이스케이프된다() throws Exception {
        String evil = "<script>alert(1)</script>";
        Store s = new Store(null, "서울", "테스트구", evil + "</script><img src=x onerror=alert(2)>", "주소 " + evil, "\"><b>x</b>",
                true, "37.5", "127.0", "02-0000-0000", "bad handle<script>", "javascript:alert(3)", "javascript:alert(4)",
                new NetworkType(true, false, false, false, false), new ArrayList<>());
        em.persist(s);
        em.flush();
        em.clear();

        String html = body("/store/" + s.getId());
        assertThat(html).doesNotContain("<script>alert(1)", "<img src=x", "<b>x</b>", "href=\"javascript", "alert(1)</script>");
        assertThat(html).contains("&lt;script&gt;alert(1)&lt;/script&gt;");
        // JSON-LD 안에서는 < > & 가 유니코드 이스케이프라 script를 닫을 수 없다
        int start = html.indexOf("application/ld+json");
        String ld = html.substring(start, html.indexOf("</script>", start));
        assertThat(ld).contains("\\u003cscript\\u003e").doesNotContain("<", "</");
        // 목록에서도 이스케이프
        assertThat(body("/search?q=img")).doesNotContain("<img src=x onerror");
    }

    @Test
    void cs_폼_제출은_Discord로_보내고_성공_문구를_보여_준다() throws Exception {
        when(discordService.sendWebhookMessage(any(), any(), any(), any(), any())).thenReturn(HttpStatus.NO_CONTENT);
        mockMvc.perform(multipart("/cs")
                        .param("email", "a@example.com").param("cstype", "기타").param("content", "문의"))
                .andExpect(status().isSeeOther()).andExpect(redirectedUrl("/cs?done=1"));
        assertThat(body("/cs?done=1")).contains("문의 내역 등록이 완료되었습니다!");
        assertThat(body("/cs")).doesNotContain("문의 내역 등록이 완료되었습니다!");
        verify(discordService).sendWebhookMessage(org.mockito.ArgumentMatchers.eq("a@example.com"),
                org.mockito.ArgumentMatchers.eq("문의"), org.mockito.ArgumentMatchers.eq("기타"), any(), org.mockito.ArgumentMatchers.isNull());
    }

    @Test
    void cs_필수값이_없거나_이미지가_잘못되면_400이고_전송하지_않는다() throws Exception {
        mockMvc.perform(multipart("/cs").param("email", "a@example.com")).andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/cs").file(new MockMultipartFile("image", "x.png", "image/png", "not an image".getBytes()))
                        .param("email", "a@example.com").param("cstype", "기타").param("content", "문의"))
                .andExpect(status().isBadRequest());
        org.mockito.Mockito.verifyNoInteractions(discordService);
    }

    @Test
    void city2는_city1_없이는_버린다() throws Exception {
        String html = body("/search?city2=테스트구");
        assertThat(html).contains("<b>전국</b>").doesNotContain("name=\"city2\" value=\"테스트구\"");
    }

    @Test
    void 카카오맵_링크는_가게_이름의_쉼표를_인코딩한다() throws Exception {
        Store st = new Store(null, "서울", "테스트구", "가게, 둘", "주소", null, true, "37.5", "127.0", null, null, null, null,
                new NetworkType(true, false, false, false, false), new ArrayList<>());
        em.persist(st);
        em.flush();
        em.clear();
        assertThat(body("/store/" + st.getId()))
                .contains("href=\"https://map.kakao.com/link/to/%EA%B0%80%EA%B2%8C%2C%20%EB%91%98,37.5,127.0\"");
    }

    @Test
    void 잘못된_요청은_사이트_레이아웃의_4xx_페이지로_나오고_API는_JSON이다() throws Exception {
        String html = mockMvc.perform(get("/error").requestAttr("jakarta.servlet.error.status_code", 413)
                        .accept(org.springframework.http.MediaType.TEXT_HTML))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(html).contains("class=\"page-main error-page\"", "<title>413 | Goraku</title>");
        // MockMvc는 오류 디스패치를 하지 않으므로 /error 를 직접 불러, JSON을 요구하는 API 요청이 JSON으로 남는지 본다.
        mockMvc.perform(get("/api/v1/store/detail?storeId=abc").accept(org.springframework.http.MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/error").requestAttr("jakarta.servlet.error.status_code", 400)
                        .requestAttr("jakarta.servlet.error.request_uri", "/api/v1/store/detail")
                        .accept(org.springframework.http.MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", org.hamcrest.Matchers.containsString("json")));
    }
}
