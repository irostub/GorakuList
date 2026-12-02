package me.nirobase.goraku.cs;

import lombok.RequiredArgsConstructor;
import me.nirobase.goraku.cs.discord.DiscordService;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class CsService {
    private final DiscordService discordService;

    public HttpStatusCode sendCsRequest(CsRequest csRequest, DiscordService.Attachment image) {
        HttpStatusCode status = discordService.sendWebhookMessage(
                csRequest.getEmail(),
                csRequest.getContent(),
                csRequest.getCstype(),
                csRequest.getFooter(),
                image);
        return status.is2xxSuccessful() ? HttpStatus.OK : status;
    }
}
