package me.nirobase.goraku.search;

/** 문자열 좌표를 숫자로. 한국 안(위도 33~39, 경도 124~132)이 아니거나 숫자가 아니면 null. */
public final class Coordinates {
    public static final double LAT_MIN = 33, LAT_MAX = 39, LNG_MIN = 124, LNG_MAX = 132;

    private Coordinates() {
    }

    public static Double parseLat(String raw) {
        return parse(raw, LAT_MIN, LAT_MAX);
    }

    public static Double parseLng(String raw) {
        return parse(raw, LNG_MIN, LNG_MAX);
    }

    public static boolean validLat(Double v) {
        return v != null && !v.isNaN() && v >= -90 && v <= 90;
    }

    public static boolean validLng(Double v) {
        return v != null && !v.isNaN() && v >= -180 && v <= 180;
    }

    private static Double parse(String raw, double min, double max) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            double v = Double.parseDouble(raw.strip());
            return Double.isFinite(v) && v >= min && v <= max ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
