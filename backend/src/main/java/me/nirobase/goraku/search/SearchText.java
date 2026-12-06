package me.nirobase.goraku.search;

import java.text.Normalizer;
import java.util.Locale;

/**
 * 검색용 정규화와 초성 추출. 저장(엔티티 콜백, Flyway 채우기)과 검색어 처리가 같은 규칙을 쓴다.
 * 정규화: NFKC, 소문자, 글자·숫자(한글 포함)만 남기고 공백·기호는 제거.
 */
public final class SearchText {
    private static final String CHOSUNG = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";
    private static final char SYLLABLE_FIRST = '가';
    private static final char SYLLABLE_LAST = '힣';
    private static final int JUNG_JONG = 21 * 28;

    private SearchText() {
    }

    public static String normalize(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        // NFKC 로 전각 문자 등을 접는다. 호환 자모(ㄱ-ㅎ)는 NFKC 가 조합형 자모로 바꿔 버리므로 그대로 둔다.
        StringBuilder folded = new StringBuilder(value.length());
        StringBuilder segment = new StringBuilder();
        value.codePoints().forEach(cp -> {
            if (cp >= 0x3130 && cp <= 0x318F) {
                folded.append(Normalizer.normalize(segment, Normalizer.Form.NFKC));
                segment.setLength(0);
                folded.appendCodePoint(cp);
            } else {
                segment.appendCodePoint(cp);
            }
        });
        folded.append(Normalizer.normalize(segment, Normalizer.Form.NFKC));
        String lower = folded.toString().toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder(lower.length());
        lower.codePoints().forEach(cp -> {
            if (Character.isLetterOrDigit(cp)) {
                sb.appendCodePoint(cp);
            }
        });
        return sb.toString();
    }

    /** 필드 경계 표시. normalize 결과에는 나오지 않아서 검색어가 필드를 가로질러 맞지 않는다. */
    public static final char SEPARATOR = '|';

    /** 여러 값을 각각 정규화해 SEPARATOR 로 이어 붙인다(비어 있는 값은 건너뜀). */
    public static String join(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            String n = normalize(p);
            if (n.isEmpty()) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(SEPARATOR);
            }
            sb.append(n);
        }
        return sb.toString();
    }

    /** 정규화된 문자열에서 한글 음절은 초성으로, 나머지는 그대로 바꾼다. */
    public static String chosung(String normalized) {
        if (normalized == null || normalized.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(normalized.length());
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (c >= SYLLABLE_FIRST && c <= SYLLABLE_LAST) {
                sb.append(CHOSUNG.charAt((c - SYLLABLE_FIRST) / JUNG_JONG));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** 정규화된 검색어가 비어 있지 않고 전부 한글 자음(ㄱ-ㅎ)이면 초성 검색이다. */
    public static boolean isChosungOnly(String normalized) {
        if (normalized == null || normalized.isEmpty()) {
            return false;
        }
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (c < 'ㄱ' || c > 'ㅎ') {
                return false;
            }
        }
        return true;
    }

    /** 가게 search_text: 이름 + 주소 + 시/도 + 구/군. */
    public static String store(String name, String address, String city1, String city2) {
        return join(name, address, city1, city2);
    }

    /** 기계 search_text: 한글 이름 + 약칭 + 영문 이름. */
    public static String machine(String koName, String shortName, String enName) {
        return join(koName, shortName, enName);
    }
}
