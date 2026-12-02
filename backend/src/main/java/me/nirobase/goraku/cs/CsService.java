package me.nirobase.goraku.cs;

import lombok.RequiredArgsConstructor;
import me.nirobase.goraku.cs.discord.DiscordService;
import me.nirobase.goraku.cs.imgur.ImgurService;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class CsService {
    private final ImgurService imgurService;
    private final DiscordService discordService;

    public HttpStatusCode sendCsRequest(CsRequest csRequest, byte[] image) {
        String imageLink = image != null ? imgurService.uploadImage(image) : null;

        HttpStatusCode status = discordService.sendWebhookMessage(
                csRequest.getEmail(),
                csRequest.getContent(),
                csRequest.getCstype(),
                csRequest.getFooter(),
                imageLink);

        return status.is2xxSuccessful() ? HttpStatus.OK : status;
    }
}
