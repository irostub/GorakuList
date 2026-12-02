package me.nirobase.goraku.web;

import org.springframework.util.StringUtils;

import java.util.regex.Pattern;

/** DB에서 온 주소·계정을 링크/이미지에 쓰기 전에 거르는 도우미(javascript: 같은 스킴 차단). */
public final class SafeUrls {
    private static final Pattern HTTP = Pattern.compile("^https?://[^\\s<>\"']+$", Pattern.CASE_INSENSITIVE);
    private static final Pattern TWITTER = Pattern.compile("^[A-Za-z0-9_]{1,15}$");

    private SafeUrls() {
    }

    /** http(s) 주소면 그대로, 아니면 null. */
    public static String http(String url) {
        if (!StringUtils.hasText(url)) {
            return null;
        }
        String trimmed = url.trim();
        return HTTP.matcher(trimmed).matches() ? trimmed : null;
    }

    /** 트위터 계정(앞의 @ 허용)이면 @ 없는 계정, 아니면 null. */
    public static String twitterHandle(String twitter) {
        if (!StringUtils.hasText(twitter)) {
            return null;
        }
        String t = twitter.trim();
        if (t.startsWith("@")) {
            t = t.substring(1);
        }
        return TWITTER.matcher(t).matches() ? t : null;
    }
}
