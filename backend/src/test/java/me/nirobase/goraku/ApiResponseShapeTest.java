package me.nirobase.goraku;

import jakarta.persistence.EntityManager;
import me.nirobase.goraku.cs.discord.DiscordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 예전 화면(goraku-client)이 호출하는 API의 경로와 응답 형태가 유지되는지 확인한다.
 * 운영 전환 전까지 예전 화면이 이 API를 쓴다. 응답 키가 바뀌면 여기서 깨진다.
 */
@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class ApiResponseShapeTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    EntityManager em;
    @Autowired
    CacheManager cacheManager;
    @MockitoBean
    DiscordService discordService;

    TestFixtures f;

    @BeforeEach
    void init() {
        cacheManager.getCacheNames().forEach(n -> cacheManager.getCache(n).clear());
        f = TestFixtures.persist(em);
    }

    @Test
    void 통합검색_응답은_Response와_페이징_키를_가진다() throws Exception {
        mockMvc.perform(get("/api/v1/store/integration-search")
                        .param("integrationSearch", "오락실")
                        .param("limit", "2")
                        .param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("N-9200"))
                .andExpect(jsonPath("$.currentPage").value(0))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.numberOfElements").value(2))
                .andExpect(jsonPath("$.limit").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.empty").value(false))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(f.a.getId()))
                .andExpect(jsonPath("$.data[0].city1").value("서울"))
                .andExpect(jsonPath("$.data[0].city2").value("테스트구"))
                .andExpect(jsonPath("$.data[0].name").value("테스트 오락실 A"))
                .andExpect(jsonPath("$.data[0].address").value("테스트 주소"))
                .andExpect(jsonPath("$.data[0].isop").value(true))
                .andExpect(jsonPath("$.data[0].latitude").value("37.5000"))
                .andExpect(jsonPath("$.data[0].longitude").value("127.0000"))
                .andExpect(jsonPath("$.data[0].networkType.k").value(true))
                .andExpect(jsonPath("$.data[0].networkType.n").value(false))
                .andExpect(jsonPath("$.data[0].networkType.s").value(false))
                .andExpect(jsonPath("$.data[0].networkType.t").value(true))
                .andExpect(jsonPath("$.data[0].networkType.a").value(false))
                .andExpect(jsonPath("$.data[0].storeMachines").isEmpty());
    }

    @Test
    void 가게_상세_응답은_기계_목록과_상위_기계를_포함한다() throws Exception {
        mockMvc.perform(get("/api/v1/store/detail").param("storeId", String.valueOf(f.a.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("N-9200"))
                .andExpect(jsonPath("$.data.id").value(f.a.getId()))
                .andExpect(jsonPath("$.data.name").value("테스트 오락실 A"))
                .andExpect(jsonPath("$.data.storeMachines.length()").value(1))
                .andExpect(jsonPath("$.data.storeMachines[0].machineCount").value(3))
                .andExpect(jsonPath("$.data.storeMachines[0].machine.koName").value("테스트 리듬 1"))
                .andExpect(jsonPath("$.data.storeMachines[0].machine.enName").value("TEST RHYTHM 1"))
                .andExpect(jsonPath("$.data.storeMachines[0].machine.shortName").value("리듬1"))
                .andExpect(jsonPath("$.data.storeMachines[0].machine.category").value("RHYTHM"))
                .andExpect(jsonPath("$.data.storeMachines[0].machine.parent.koName").value("테스트 리듬 시리즈"));
    }

    @Test
    void 기계_이름_자동완성은_상위_기계가_있는_기계의_한글_이름_목록이다() throws Exception {
        mockMvc.perform(get("/api/v1/machine/search").param("machineName", "테스트").param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("N-9200"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data", org.hamcrest.Matchers.containsInAnyOrder("테스트 리듬 1", "테스트 격투 1")));
    }

    @Test
    @SuppressWarnings("deprecation")
    void 기계_시리즈_목록은_짧은_이름순이다() throws Exception {
        mockMvc.perform(get("/api/v1/machine/category"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].shortName").value("격투"))
                .andExpect(jsonPath("$.data[1].shortName").value("리듬"));
    }

    static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private MockMultipartFile csJson() {
        return new MockMultipartFile("csRequest", "", "application/json",
                "{\"email\":\"test@example.com\",\"cstype\":\"문의\",\"content\":\"내용\",\"footer\":\"푸터\"}".getBytes());
    }

    @Test
    void 고객문의_이미지가_없으면_글만_Discord로_보내고_200을_돌려준다() throws Exception {
        when(discordService.sendWebhookMessage(any(), any(), any(), any(), any())).thenReturn(HttpStatus.NO_CONTENT);

        mockMvc.perform(multipart("/api/v1/cs").file(csJson()))
                .andExpect(status().isOk());

        verify(discordService).sendWebhookMessage(eq("test@example.com"), eq("내용"), eq("문의"), eq("푸터"), isNull());
    }

    @Test
    void 고객문의_이미지가_있으면_첨부로_넘긴다() throws Exception {
        when(discordService.sendWebhookMessage(any(), any(), any(), any(), any())).thenReturn(HttpStatus.NO_CONTENT);
        MockMultipartFile image = new MockMultipartFile("image", "a.png", "image/png", PNG);

        mockMvc.perform(multipart("/api/v1/cs").file(csJson()).file(image))
                .andExpect(status().isOk());

        ArgumentCaptor<DiscordService.Attachment> captor = ArgumentCaptor.forClass(DiscordService.Attachment.class);
        verify(discordService).sendWebhookMessage(eq("test@example.com"), eq("내용"), eq("문의"), eq("푸터"), captor.capture());
        assertThat(captor.getValue().contentType()).isEqualTo("image/png");
        assertThat(captor.getValue().bytes()).containsExactly(PNG);
    }

    @Test
    void 고객문의_content_type의_파라미터는_떼고_정규화한다() throws Exception {
        when(discordService.sendWebhookMessage(any(), any(), any(), any(), any())).thenReturn(HttpStatus.NO_CONTENT);
        MockMultipartFile image = new MockMultipartFile("image", "a.png", "IMAGE/PNG; charset=binary", PNG);

        mockMvc.perform(multipart("/api/v1/cs").file(csJson()).file(image)).andExpect(status().isOk());

        ArgumentCaptor<DiscordService.Attachment> captor = ArgumentCaptor.forClass(DiscordService.Attachment.class);
        verify(discordService).sendWebhookMessage(any(), any(), any(), any(), captor.capture());
        assertThat(captor.getValue().contentType()).isEqualTo("image/png");
    }

    @Test
    void 고객문의_svg와_허용_목록_밖_형식은_400() throws Exception {
        MockMultipartFile svg = new MockMultipartFile("image", "a.svg", "image/svg+xml", "<svg/>".getBytes());

        mockMvc.perform(multipart("/api/v1/cs").file(csJson()).file(svg)).andExpect(status().isBadRequest());
        verifyNoInteractions(discordService);
    }

    @Test
    void 고객문의_content_type과_실제_바이트가_다르면_400() throws Exception {
        MockMultipartFile forged = new MockMultipartFile("image", "a.png", "image/png", "<html>".getBytes());

        mockMvc.perform(multipart("/api/v1/cs").file(csJson()).file(forged)).andExpect(status().isBadRequest());
        verifyNoInteractions(discordService);
    }

    @Test
    void 고객문의_Discord_전달_실패_상태는_그대로_응답한다() throws Exception {
        when(discordService.sendWebhookMessage(any(), any(), any(), any(), any())).thenReturn(HttpStatus.BAD_GATEWAY);

        mockMvc.perform(multipart("/api/v1/cs").file(csJson())).andExpect(status().isBadGateway());
    }

    @Test
    void 고객문의_이미지가_아닌_파일은_400이고_보내지_않는다() throws Exception {
        MockMultipartFile file = new MockMultipartFile("image", "a.txt", "text/plain", "x".getBytes());

        mockMvc.perform(multipart("/api/v1/cs").file(csJson()).file(file))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(discordService);
    }

    @Test
    void 없는_가게_상세는_404다() throws Exception {
        mockMvc.perform(get("/api/v1/store/detail").param("storeId", "999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void limit은_100으로_보정된다() throws Exception {
        mockMvc.perform(get("/api/v1/store/integration-search").param("limit", "100000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limit").value(100));
        mockMvc.perform(get("/api/v1/store/integration-search").param("limit", "60"))
                .andExpect(jsonPath("$.limit").value(60));
    }

    @Test
    void 삭제한_API는_더_이상_없다() throws Exception {
        mockMvc.perform(get("/api/v1/store/search")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/store/random")).andExpect(status().isNotFound());
    }
}
