package me.nirobase.goraku.web;

/**
 * 페이지 head에 들어가는 값(NextSeo 대응). jsonLd는 {@link JsonLd}가 이미 이스케이프한 JSON 문자열이다.
 */
public record Seo(String title, String description, String keywords, String robots,
                  String canonical, String ogImage, String twitterDomain, String jsonLd) {
}
