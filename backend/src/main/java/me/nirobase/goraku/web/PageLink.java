package me.nirobase.goraku.web;

/** 페이지 이동 링크. url이 null이면 링크 없이 표시만 한다. */
public record PageLink(String label, String url, boolean current) {
}
