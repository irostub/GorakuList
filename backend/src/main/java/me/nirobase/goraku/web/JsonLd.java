package me.nirobase.goraku.web;

import me.nirobase.goraku.store.StoreDto;
import org.springframework.util.StringUtils;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/** 가게 상세의 JSON-LD(EntertainmentBusiness). script 태그 안에 넣어도 안전하도록 <, >, &를 유니코드로 바꾼다. */
public final class JsonLd {
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private JsonLd() {
    }

    public static String store(StoreDto store, String siteUrl) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("@context", "https://schema.org");
        root.put("@type", "EntertainmentBusiness");
        root.put("name", store.getName());
        root.put("url", siteUrl + "/store/" + store.getId());
        if (StringUtils.hasText(store.getAddress())) {
            Map<String, Object> address = new LinkedHashMap<>();
            address.put("@type", "PostalAddress");
            address.put("streetAddress", store.getAddress());
            if (StringUtils.hasText(store.getCity1())) {
                address.put("addressRegion", store.getCity1());
            }
            if (StringUtils.hasText(store.getCity2())) {
                address.put("addressLocality", store.getCity2());
            }
            address.put("addressCountry", "KR");
            root.put("address", address);
        }
        Double lat = number(store.getLatitude());
        Double lng = number(store.getLongitude());
        if (lat != null && lng != null) {
            Map<String, Object> geo = new LinkedHashMap<>();
            geo.put("@type", "GeoCoordinates");
            geo.put("latitude", lat);
            geo.put("longitude", lng);
            root.put("geo", geo);
        }
        if (StringUtils.hasText(store.getContact())) {
            root.put("telephone", store.getContact());
        }
        String image = SafeUrls.http(store.getThumbnail());
        if (image != null) {
            root.put("image", image);
        }
        return escape(MAPPER.writeValueAsString(root));
    }

    static String escape(String json) {
        return json.replace("<", "\\u003c")
                .replace(">", "\\u003e")
                .replace("&", "\\u0026")
                .replace(" ", "\\u2028")
                .replace(" ", "\\u2029");
    }

    static Double number(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            double d = Double.parseDouble(value.trim());
            return Double.isFinite(d) ? d : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
