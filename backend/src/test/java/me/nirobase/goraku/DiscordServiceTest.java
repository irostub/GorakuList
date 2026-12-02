package me.nirobase.goraku;

import me.nirobase.goraku.config.AppProperties;
import me.nirobase.goraku.cs.discord.DiscordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;

/** Discord 웹훅 요청 본문을 실제 호출 없이 확인한다(웹훅 주소는 가짜 값). */
class DiscordServiceTest {
    static final String URL = "https://discord.test/webhook";

    MockRestServiceServer server;
    DiscordService service;

    @BeforeEach
    void init() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        AppProperties props = new AppProperties();
        props.getDiscord().setUrl(URL);
        service = new DiscordService(builder.build(), props, JsonMapper.builder().build());
    }

    @Test
    void 이미지가_없으면_JSON_본문으로_보낸다() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Content-Type", "application/json"))
                .andExpect(jsonPath("$.embeds[0].fields[0].value").value("a@example.com"))
                .andExpect(jsonPath("$.embeds[0].image").doesNotExist())
                .andRespond(withNoContent());

        assertThat(service.sendWebhookMessage("a@example.com", "내용", "문의", "푸터", null))
                .isEqualTo(HttpStatus.NO_CONTENT);
        server.verify();
    }

    @Test
    void 이미지가_있으면_multipart로_payload_json과_files0을_보내고_embed가_attachment를_가리킨다() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Content-Type", org.hamcrest.Matchers.startsWith("multipart/form-data")))
                .andExpect(content().string(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("name=\"payload_json\""),
                        org.hamcrest.Matchers.containsString("\"url\":\"attachment://image.png\""),
                        org.hamcrest.Matchers.containsString("name=\"files[0]\"; filename=\"image.png\""))))
                .andRespond(withNoContent());

        assertThat(service.sendWebhookMessage("a@example.com", "내용", "문의", "푸터",
                new DiscordService.Attachment(new byte[]{1, 2, 3}, "image/png")))
                .isEqualTo(HttpStatus.NO_CONTENT);
        server.verify();
    }
}
