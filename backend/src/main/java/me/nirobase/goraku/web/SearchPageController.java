package me.nirobase.goraku.web;

import lombok.RequiredArgsConstructor;
import me.nirobase.goraku.store.StoreDto;
import me.nirobase.goraku.store.StoreSearchCondition;
import me.nirobase.goraku.store.StoreService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** 통합 검색 + 상세 검색(지역·네트워크·폐업 여부 필터). 상태는 모두 쿼리 파라미터에 둔다. */
@Controller
@RequiredArgsConstructor
public class SearchPageController {
    static final int PAGE_SIZE = 60; // 예전 화면이 한 번에 요청하던 개수
    static final int MAX_PAGE = 10_000;
    private static final int MAX_TEXT = 100;
    private static final String CARD_LETTERS = "KNSTA";

    private final StoreService storeService;
    private final SiteInfo site;

    /** 예전 주소(/detail-search)는 쿼리를 그대로 두고 /search로 보낸다. */
    @GetMapping("/detail-search")
    public RedirectView legacy(jakarta.servlet.http.HttpServletRequest request) {
        String query = request.getQueryString();
        RedirectView view = new RedirectView("/search" + (query != null ? "?" + query : ""), true);
        view.setExpandUriTemplateVariables(false); // 쿼리에 {}가 있어도 그대로 둔다
        view.setExposeModelAttributes(false);
        view.setStatusCode(HttpStatus.MOVED_PERMANENTLY);
        return view;
    }

    @GetMapping("/search")
    public String search(@RequestParam(required = false) String q,
                         @RequestParam(required = false) String city1,
                         @RequestParam(required = false) String city2,
                         @RequestParam(required = false) List<String> card,
                         @RequestParam(required = false) String closed,
                         @RequestParam(required = false) String page,
                         Model model) {
        String keyword = clean(q);
        String c1 = clean(city1);
        String c2 = c1 == null ? null : clean(city2); // 시/도 없이 구/군만 온 값은 버린다
        Set<String> cards = parseCards(card);
        boolean includeClosed = "1".equals(closed) || "true".equalsIgnoreCase(closed);
        int pageNo = parsePage(page);

        StoreSearchCondition cond = new StoreSearchCondition();
        cond.setIntegrationSearch(keyword);
        cond.setCity1(c1);
        cond.setCity2(c2);
        // 예전 화면 동작: 카드를 하나도 안 골랐거나 다섯 개 모두 골랐으면 카드 조건을 걸지 않는다.
        if (!cards.isEmpty() && cards.size() < CARD_LETTERS.length()) {
            cond.setCardK(cards.contains("K") ? true : null);
            cond.setCardN(cards.contains("N") ? true : null);
            cond.setCardS(cards.contains("S") ? true : null);
            cond.setCardT(cards.contains("T") ? true : null);
            cond.setCardA(cards.contains("A") ? true : null);
        }
        cond.setIsOp(includeClosed ? null : true);
        cond.setLimit(PAGE_SIZE);
        cond.setPage(pageNo - 1);

        Page<StoreDto> result = storeService.integrationSearchStore(cond);
        if (result.getContent().isEmpty() && result.getTotalPages() > 0 && pageNo > result.getTotalPages()) {
            pageNo = result.getTotalPages();
            cond.setPage(pageNo - 1);
            result = storeService.integrationSearchStore(cond);
        }

        int totalPages = result.getTotalPages();
        model.addAttribute("seo", site.seo("검색 | Goraku", SiteInfo.NOINDEX, "/search"));
        model.addAttribute("q", keyword == null ? "" : keyword);
        model.addAttribute("city1", c1 == null ? "" : c1);
        model.addAttribute("city2", c2 == null ? "" : c2);
        model.addAttribute("cards", cards);
        model.addAttribute("closed", includeClosed);
        model.addAttribute("total", result.getTotalElements());
        model.addAttribute("stores", result.getContent().stream().map(StoreCard::of).toList());
        model.addAttribute("pages", pageLinks(keyword, c1, c2, cards, includeClosed, pageNo, totalPages));
        model.addAttribute("seoulGu", Locations.SEOUL_GU);
        model.addAttribute("gyeonggiGu", Locations.GYEONGGI_GU);
        model.addAttribute("cityLabel", cityLabel(c1, c2));
        model.addAttribute("cardLabel", cards.isEmpty() ? "ALL" : String.join(", ", cards));
        model.addAttribute("closedLabel", includeClosed ? "포함" : "미포함");
        return "search";
    }

    static String clean(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String v = value.strip();
        return v.length() > MAX_TEXT ? v.substring(0, MAX_TEXT) : v;
    }

    /** card=K&card=N 또는 card=K,N. K,N,S,T,A 이외 값은 버린다. */
    static Set<String> parseCards(List<String> raw) {
        Set<String> picked = new LinkedHashSet<>();
        if (raw != null) {
            for (String item : raw) {
                if (item == null) continue;
                for (String part : item.split(",")) {
                    String p = part.strip().toUpperCase();
                    if (p.length() == 1 && CARD_LETTERS.contains(p)) {
                        picked.add(p);
                    }
                }
            }
        }
        // 화면 표시 순서는 항상 K, N, S, T, A
        Set<String> ordered = new LinkedHashSet<>();
        for (char c : CARD_LETTERS.toCharArray()) {
            if (picked.contains(String.valueOf(c))) {
                ordered.add(String.valueOf(c));
            }
        }
        return ordered;
    }

    /** 1부터 시작하는 쪽 번호. 숫자가 아니거나 범위를 벗어나면 보정한다. */
    static int parsePage(String raw) {
        if (!StringUtils.hasText(raw)) {
            return 1;
        }
        try {
            long n = Long.parseLong(raw.strip());
            return (int) Math.min(Math.max(n, 1), MAX_PAGE);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    static String cityLabel(String c1, String c2) {
        if (c1 == null) {
            return "전국";
        }
        return c1 + " " + (c2 == null ? "전체" : c2);
    }

    static String url(String q, String c1, String c2, Set<String> cards, boolean closed, int page) {
        StringBuilder sb = new StringBuilder("/search");
        char sep = '?';
        if (q != null) { sb.append(sep).append("q=").append(enc(q)); sep = '&'; }
        if (c1 != null) { sb.append(sep).append("city1=").append(enc(c1)); sep = '&'; }
        if (c2 != null) { sb.append(sep).append("city2=").append(enc(c2)); sep = '&'; }
        for (String c : cards) { sb.append(sep).append("card=").append(c); sep = '&'; }
        if (closed) { sb.append(sep).append("closed=1"); sep = '&'; }
        if (page > 1) { sb.append(sep).append("page=").append(page); }
        return sb.toString();
    }

    private static String enc(String v) {
        return UriUtils.encode(v, StandardCharsets.UTF_8);
    }

    private static List<PageLink> pageLinks(String q, String c1, String c2, Set<String> cards, boolean closed,
                                            int current, int totalPages) {
        List<PageLink> links = new ArrayList<>();
        if (totalPages <= 1) {
            return links;
        }
        if (current > 1) {
            links.add(new PageLink("‹", url(q, c1, c2, cards, closed, current - 1), false));
        }
        int from = Math.max(1, current - 2);
        int to = Math.min(totalPages, current + 2);
        if (from > 1) {
            links.add(new PageLink("1", url(q, c1, c2, cards, closed, 1), false));
            if (from > 2) links.add(new PageLink("…", null, false));
        }
        for (int p = from; p <= to; p++) {
            links.add(new PageLink(String.valueOf(p), p == current ? null : url(q, c1, c2, cards, closed, p), p == current));
        }
        if (to < totalPages) {
            if (to < totalPages - 1) links.add(new PageLink("…", null, false));
            links.add(new PageLink(String.valueOf(totalPages), url(q, c1, c2, cards, closed, totalPages), false));
        }
        if (current < totalPages) {
            links.add(new PageLink("›", url(q, c1, c2, cards, closed, current + 1), false));
        }
        return links;
    }
}
