package me.nirobase.goraku.cs.discord;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.nirobase.goraku.config.AppProperties;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RequiredArgsConstructor
@Service
public class DiscordService {
    private final RestClient restClient;
    private final AppProperties appProperties;

    public HttpStatusCode sendWebhookMessage(String email, String content, String cstype, String footer, String imageLink) {
        log.info("[DiscordService.sendWebhookMessage] cstype={}, hasImage={}", cstype, imageLink != null);
        Map<String, String> embed = new LinkedHashMap<>();
        embed.put("email", email);
        embed.put("content", content);
        embed.put("cstype", cstype);
        DiscordWebhookRequest body = DiscordWebhookRequest.createDiscordWebhookRequest(embed, footer, imageLink);

        return restClient.post()
                .uri(appProperties.getDiscord().getUrl())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toBodilessEntity()
                .getStatusCode();
    }
}
