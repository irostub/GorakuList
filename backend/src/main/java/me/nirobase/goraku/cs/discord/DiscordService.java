package me.nirobase.goraku.cs.discord;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.nirobase.goraku.config.AppProperties;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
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

    /** 첨부 이미지. contentType은 image/* 로 확인된 값이어야 한다. */
    public record Attachment(byte[] bytes, String contentType) {
        /** 사용자가 보낸 파일 이름은 쓰지 않고 형식에서 이름을 만든다. */
        String filename() {
            String ext = contentType.substring(contentType.indexOf('/') + 1).replaceAll("[^a-zA-Z0-9]", "");
            return "image." + (ext.isEmpty() ? "bin" : ext);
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

        RestClient.RequestBodySpec request = restClient.post().uri(appProperties.getDiscord().getUrl());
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
    }
}
