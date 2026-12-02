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

    @Getter @Setter
    public static class Discord {
        /** 고객문의를 보낼 Discord 웹훅 주소. */
        private String url = "";
    }
}
