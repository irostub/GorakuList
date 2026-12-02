package me.nirobase.goraku.cs.discord;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** 고객문의에 첨부할 수 있는 이미지 형식(허용 목록)과 매직 바이트 확인. */
public final class ImageType {
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/png", "png", "image/jpeg", "jpg", "image/gif", "gif", "image/webp", "webp");

    private ImageType() {
    }

    static String extensionOf(String contentType) {
        return EXTENSIONS.getOrDefault(contentType, "bin");
    }

    /** content-type 헤더를 ';' 앞까지, 소문자로 정리한다. */
    public static String normalize(String contentType) {
        if (contentType == null) {
            return "";
        }
        int semi = contentType.indexOf(';');
        return (semi >= 0 ? contentType.substring(0, semi) : contentType).trim().toLowerCase(Locale.ROOT);
    }

    /** 허용 형식이고 파일 내용이 그 형식이 맞으면 정규화된 content-type, 아니면 empty. */
    public static Optional<String> validate(String contentType, byte[] bytes) {
        String type = normalize(contentType);
        if (!EXTENSIONS.containsKey(type) || !matchesMagic(type, bytes)) {
            return Optional.empty();
        }
        return Optional.of(type);
    }

    private static boolean matchesMagic(String type, byte[] b) {
        return switch (type) {
            case "image/png" -> startsWith(b, 0x89, 0x50, 0x4E, 0x47);
            case "image/jpeg" -> startsWith(b, 0xFF, 0xD8, 0xFF);
            case "image/gif" -> startsWith(b, 0x47, 0x49, 0x46, 0x38);
            case "image/webp" -> startsWith(b, 'R', 'I', 'F', 'F') && b.length >= 12
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            default -> false;
        };
    }

    private static boolean startsWith(byte[] b, int... expected) {
        if (b.length < expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if ((b[i] & 0xFF) != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
