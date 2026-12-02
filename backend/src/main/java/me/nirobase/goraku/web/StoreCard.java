package me.nirobase.goraku.web;

import me.nirobase.goraku.store.NetworkType;
import me.nirobase.goraku.store.StoreDto;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/** 검색 결과 한 줄(DetailSearchListItem). */
public record StoreCard(Long id, String name, String address, String uptime, String thumbnail,
                        boolean hasNetwork, List<String> cards) {

    public static StoreCard of(StoreDto s) {
        return new StoreCard(s.getId(), s.getName(),
                StringUtils.hasText(s.getAddress()) ? s.getAddress() : null,
                StringUtils.hasText(s.getUptime()) ? s.getUptime() : null,
                SafeUrls.http(s.getThumbnail()),
                s.getNetworkType() != null, cards(s.getNetworkType()));
    }

    /** 값이 true인 카드 네트워크 글자(K, N, S, T, A) 순서대로. */
    public static List<String> cards(NetworkType n) {
        List<String> result = new ArrayList<>();
        if (n == null) {
            return result;
        }
        if (Boolean.TRUE.equals(n.getK())) result.add("K");
        if (Boolean.TRUE.equals(n.getN())) result.add("N");
        if (Boolean.TRUE.equals(n.getS())) result.add("S");
        if (Boolean.TRUE.equals(n.getT())) result.add("T");
        if (Boolean.TRUE.equals(n.getA())) result.add("A");
        return result;
    }
}
