package me.nirobase.goraku.search;

/** 자동완성 후보. type 은 "store" 또는 "machine", sub 는 가게면 주소, 기계면 영문 이름(없으면 약칭). */
public record SuggestItem(String type, Long id, String label, String sub) {
}
