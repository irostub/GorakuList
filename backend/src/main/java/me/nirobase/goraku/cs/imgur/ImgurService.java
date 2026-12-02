package me.nirobase.goraku.cs.imgur;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.nirobase.goraku.config.AppProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Base64;

@Slf4j
@RequiredArgsConstructor
@Service
public class ImgurService {
    private final RestClient restClient;
    private final AppProperties appProperties;

    /** 이미지를 올리고 링크를 돌려준다. Imgur 설정이 없으면 올리지 않고 null. */
    public String uploadImage(byte[] image) {
        AppProperties.Imgur imgur = appProperties.getImgur();
        if (!imgur.isConfigured()) {
            log.warn("[ImgurService.uploadImage] imgur is not configured, image skipped");
            return null;
        }
        ImgurImagePostResponse response = restClient.post()
                .uri(imgur.getUrl())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .header("Authorization", imgur.getAccessToken())
                .accept(MediaType.APPLICATION_JSON)
                .body(Base64.getEncoder().encodeToString(image))
                .retrieve()
                .body(ImgurImagePostResponse.class);
        return response == null || response.data() == null ? null : response.data().link();
    }
}
