package me.nirobase.goraku.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** 외부 서비스 설정. 값은 환경변수로만 받는다(application.properties 참고). */
@Getter @Setter
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private Discord discord = new Discord();
    private Imgur imgur = new Imgur();

    @Getter @Setter
    public static class Discord {
        /** 고객문의를 보낼 Discord 웹훅 주소. */
        private String url = "";
    }

    @Getter @Setter
    public static class Imgur {
        /** 이미지 업로드 API 주소. 비어 있으면 첨부 이미지는 올리지 않는다. */
        private String url = "";
        private String accessToken = "";

        public boolean isConfigured() {
            return !url.isBlank() && !accessToken.isBlank();
        }
    }
}
