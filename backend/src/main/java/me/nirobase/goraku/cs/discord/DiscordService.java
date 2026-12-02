package me.nirobase.goraku.cs.discord;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.nirobase.goraku.config.AppProperties;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Service
public class DiscordService {
    private final RestClient restClient;
    private final AppProperties appProperties;
    private final JsonMapper jsonMapper;

    /** 첨부 이미지. contentType은 {@link ImageType}으로 확인된 정규화 값(예: image/png)이다. */
    public record Attachment(byte[] bytes, String contentType) {
        /** 사용자가 보낸 파일 이름은 쓰지 않고 형식에서 이름을 만든다. */
        String filename() {
            return "image." + ImageType.extensionOf(contentType);
        }
    }

    public HttpStatusCode sendWebhookMessage(String email, String content, String cstype, String footer, Attachment image) {
        log.info("[DiscordService.sendWebhookMessage] cstype={}, hasImage={}", cstype, image != null);
        Map<String, String> embed = new LinkedHashMap<>();
        embed.put("email", email);
        embed.put("content", content);
        embed.put("cstype", cstype);
        String imageUrl = image != null ? "attachment://" + image.filename() : null;
        DiscordWebhookRequest body = DiscordWebhookRequest.createDiscordWebhookRequest(embed, footer, imageUrl);

        String url = appProperties.getDiscord().getUrl();
        if (url == null || url.isBlank()) {
            log.error("[DiscordService.sendWebhookMessage] webhook url is not configured");
            return HttpStatus.SERVICE_UNAVAILABLE;
        }

        // 예외 메시지에는 웹훅 URL(토큰 포함)이 들어 있으므로 로그에는 클래스 이름과 상태 코드만 남긴다.
        try {
            RestClient.RequestBodySpec request = restClient.post().uri(url);
            if (image == null) {
                return request.contentType(MediaType.APPLICATION_JSON).body(body)
                        .retrieve().toBodilessEntity().getStatusCode();
            }
            MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
            parts.add("payload_json", jsonMapper.writeValueAsString(body));
            parts.add("files[0]", new ByteArrayResource(image.bytes()) {
                @Override
                public String getFilename() {
                    return image.filename();
                }
            });
            return request.contentType(MediaType.MULTIPART_FORM_DATA).body(parts)
                    .retrieve().toBodilessEntity().getStatusCode();
        } catch (RestClientException e) {
            Integer upstream = e instanceof RestClientResponseException r ? r.getStatusCode().value() : null;
            log.error("[DiscordService.sendWebhookMessage] discord call failed: {}, upstreamStatus={}",
                    e.getClass().getSimpleName(), upstream);
            return HttpStatus.BAD_GATEWAY;
        } catch (RuntimeException e) {
            // 잘못된 웹훅 URL 형식(IllegalArgumentException), 직렬화 실패 등. 메시지에 URL이 들어갈 수 있어 같은 방식으로만 남긴다.
            log.error("[DiscordService.sendWebhookMessage] discord call failed before sending: {}",
                    e.getClass().getSimpleName());
            return HttpStatus.BAD_GATEWAY;
        }
    }
}
