package me.nirobase.goraku.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;

/** 사이트 주소(goraku.site-url)와 페이지 공통 메타를 만든다. 템플릿에서는 ${@siteInfo...}, ${site...}로 쓴다. */
@Component("siteInfo")
public class SiteInfo {
    public static final String DEFAULT_DESCRIPTION =
            "Goraku는 지역별, 기체별 검색을 통해 한국 오락실을 검색할 수 있는 사이트입니다";
    public static final String DEFAULT_KEYWORDS =
            "Goraku,오락실,동네 오락실,오락실 찾기,오락실 위치,오락실 주소,오락실 영업시간";
    public static final String INDEX = "index,follow";
    public static final String NOINDEX = "noindex,nofollow";

    private final String url;
    private final String host;

    public SiteInfo(@Value("${goraku.site-url:https://goraku.nirobase.me}") String url) {
        String trimmed = url == null ? "" : url.strip();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("goraku.site-url 이 올바른 주소가 아닙니다: " + url, e);
        }
        String scheme = uri.getScheme();
        if (!uri.isAbsolute() || scheme == null
                || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                || uri.getHost() == null) {
            throw new IllegalArgumentException("goraku.site-url 은 호스트가 있는 http(s) 절대 주소여야 합니다: " + url);
        }
        this.url = trimmed;
        this.host = uri.getHost();
    }

    /** 끝 슬래시 없는 사이트 주소. */
    public String getUrl() {
        return url;
    }

    public String getHost() {
        return host;
    }

    public String abs(String path) {
        return url + path;
    }

    public Seo seo(String title, String robots, String path) {
        return seo(title, DEFAULT_DESCRIPTION, DEFAULT_KEYWORDS, robots, path, null, null);
    }

    public Seo seo(String title, String description, String keywords, String robots, String path,
                   String ogImage, String jsonLd) {
        return new Seo(title, description, keywords, robots,
                path == null ? null : abs(path),
                ogImage != null ? ogImage : abs("/img/logo_open_graph.png"),
                getHost(), jsonLd);
    }
}
