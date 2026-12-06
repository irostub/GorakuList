package me.nirobase.goraku.web;

import lombok.RequiredArgsConstructor;
import me.nirobase.goraku.machine.Machine;
import me.nirobase.goraku.machine.MachineService;
import me.nirobase.goraku.search.Coordinates;
import me.nirobase.goraku.store.StoreDto;
import me.nirobase.goraku.store.StoreSearchCondition;
import me.nirobase.goraku.store.StoreService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.view.RedirectView;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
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
    private final MachineService machineService;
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

    /** 화면이 쓰는 검색 상태. 모두 URL 쿼리(또는 경로)에서 온다. */
    record Params(String q, String c1, String c2, Set<String> cards, boolean closed, Long machine,
                  Double lat, Double lng) {
        boolean near() {
            return lat != null && lng != null;
        }

        boolean isDefaultFilter() {
            return q == null && cards.isEmpty() && !closed && !near();
        }
    }

    @GetMapping("/search")
    public String search(@RequestParam(required = false) String q,
                         @RequestParam(required = false) String city1,
                         @RequestParam(required = false) String city2,
                         @RequestParam(required = false) List<String> card,
                         @RequestParam(required = false) String closed,
                         @RequestParam(required = false) String machine,
                         @RequestParam(required = false) String sort,
                         @RequestParam(required = false) String lat,
                         @RequestParam(required = false) String lng,
                         @RequestParam(required = false) String page,
                         Model model) {
        String c1 = clean(city1);
        String c2 = c1 == null ? null : clean(city2); // 시/도 없이 구/군만 온 값은 버린다
        Params params = params(q, c1, c2, card, closed, parseMachine(machine), sort, lat, lng);
        render(model.asMap(), params, "/search", parsePage(page), total -> site.seo("검색 | Goraku", SiteInfo.NOINDEX, "/search"));
        return "search";
    }

    /** 기계별 설치 가게(그 기계와 하위 기계). 없는 기계는 404. */
    @GetMapping("/machine/{id:\\d{1,18}}")
    public ModelAndView machinePage(@PathVariable long id,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(required = false) String city1,
                                    @RequestParam(required = false) String city2,
                                    @RequestParam(required = false) List<String> card,
                                    @RequestParam(required = false) String closed,
                                    @RequestParam(required = false) String sort,
                                    @RequestParam(required = false) String lat,
                                    @RequestParam(required = false) String lng,
                                    @RequestParam(required = false) String page) {
        Machine machine = machineService.findById(id).orElse(null);
        if (machine == null) {
            return notFound();
        }
        String c1 = clean(city1);
        String c2 = c1 == null ? null : clean(city2);
        Params params = params(q, c1, c2, card, closed, id, sort, lat, lng);
        String base = "/machine/" + id;
        ModelAndView mav = new ModelAndView("search");
        int pageNo = parsePage(page);
        render(mav.getModel(), params, base, pageNo, total -> filterPageSeo(machine.getKoName() + " | Goraku", base, params, pageNo, total));
        return mav;
    }

    @GetMapping("/region/{city1}")
    public ModelAndView regionPage(@PathVariable String city1,
                                   @RequestParam(required = false) String q,
                                   @RequestParam(required = false) List<String> card,
                                   @RequestParam(required = false) String closed,
                                   @RequestParam(required = false) String machine,
                                   @RequestParam(required = false) String sort,
                                   @RequestParam(required = false) String lat,
                                   @RequestParam(required = false) String lng,
                                   @RequestParam(required = false) String page) {
        return region(city1, null, q, card, closed, machine, sort, lat, lng, page);
    }

    @GetMapping("/region/{city1}/{city2}")
    public ModelAndView regionPage(@PathVariable String city1, @PathVariable String city2,
                                   @RequestParam(required = false) String q,
                                   @RequestParam(required = false) List<String> card,
                                   @RequestParam(required = false) String closed,
                                   @RequestParam(required = false) String machine,
                                   @RequestParam(required = false) String sort,
                                   @RequestParam(required = false) String lat,
                                   @RequestParam(required = false) String lng,
                                   @RequestParam(required = false) String page) {
        return region(city1, city2, q, card, closed, machine, sort, lat, lng, page);
    }

    private ModelAndView region(String city1, String city2, String q, List<String> card, String closed,
                                String machine, String sort, String lat, String lng, String page) {
        if (!storeService.regionExists(city1, city2)) {
            return notFound();
        }
        Params params = params(q, city1, city2, card, closed, parseMachine(machine), sort, lat, lng);
        String base = "/region/" + pathSeg(city1) + (city2 == null ? "" : "/" + pathSeg(city2));
        ModelAndView mav = new ModelAndView("search");
        int pageNo = parsePage(page);
        render(mav.getModel(), params, base, pageNo,
                total -> filterPageSeo(city1 + (city2 == null ? "" : " " + city2) + " | Goraku", base, params, pageNo, total));
        return mav;
    }

    private Seo filterPageSeo(String title, String base, Params params, int pageNo, long total) {
        String path = pageNo > 1 ? base + "?page=" + pageNo : base;
        return site.seo(title, params.isDefaultFilter() && total > 0 ? SiteInfo.INDEX : SiteInfo.NOINDEX, path);
    }

    private static ModelAndView notFound() {
        ModelAndView mav = new ModelAndView("error/404");
        mav.setStatus(HttpStatus.NOT_FOUND);
        return mav;
    }

    private Params params(String q, String c1, String c2, List<String> card, String closed, Long machine,
                          String sort, String lat, String lng) {
        Double la = null;
        Double ln = null;
        if ("near".equals(sort)) {
            la = parseCoordinate(lat);
            ln = parseCoordinate(lng);
            if (!Coordinates.validLat(la) || !Coordinates.validLng(ln)) { // 범위 밖이면 거리순을 쓰지 않는다
                la = null;
                ln = null;
            }
        }
        return new Params(clean(q), c1, c2, parseCards(card),
                "1".equals(closed) || "true".equalsIgnoreCase(closed), machine, la, ln);
    }

    private void render(Map<String, Object> model, Params p, String base, int pageNo,
                        java.util.function.LongFunction<Seo> seoFor) {
        StoreSearchCondition cond = new StoreSearchCondition();
        cond.setIntegrationSearch(p.q());
        cond.setCity1(p.c1());
        cond.setCity2(p.c2());
        // 예전 화면 동작: 카드를 하나도 안 골랐거나 다섯 개 모두 골랐으면 카드 조건을 걸지 않는다.
        if (!p.cards().isEmpty() && p.cards().size() < CARD_LETTERS.length()) {
            cond.setCardK(p.cards().contains("K") ? true : null);
            cond.setCardN(p.cards().contains("N") ? true : null);
            cond.setCardS(p.cards().contains("S") ? true : null);
            cond.setCardT(p.cards().contains("T") ? true : null);
            cond.setCardA(p.cards().contains("A") ? true : null);
        }
        cond.setIsOp(p.closed() ? null : true);
        cond.setMachineId(p.machine());
        cond.setLatitude(p.lat());
        cond.setLongitude(p.lng());
        cond.setLimit(PAGE_SIZE);
        cond.setPage(pageNo - 1);

        Page<StoreDto> result = storeService.integrationSearchStore(cond);
        if (result.getContent().isEmpty() && result.getTotalPages() > 0 && pageNo > result.getTotalPages()) {
            pageNo = result.getTotalPages();
            cond.setPage(pageNo - 1);
            result = storeService.integrationSearchStore(cond);
        }

        int totalPages = result.getTotalPages();
        model.put("seo", seoFor.apply(result.getTotalElements()));
        model.put("q", p.q() == null ? "" : p.q());
        model.put("city1", p.c1() == null ? "" : p.c1());
        model.put("city2", p.c2() == null ? "" : p.c2());
        model.put("cards", p.cards());
        model.put("closed", p.closed());
        model.put("machineId", p.machine());
        model.put("nearLat", p.near() ? plain(p.lat()) : null);
        model.put("nearLng", p.near() ? plain(p.lng()) : null);
        model.put("total", result.getTotalElements());
        model.put("stores", result.getContent().stream().map(StoreCard::of).toList());
        model.put("pages", pageLinks(base, p, pageNo, totalPages));
        model.put("seoulGu", Locations.SEOUL_GU);
        model.put("gyeonggiGu", Locations.GYEONGGI_GU);
        model.put("cityLabel", cityLabel(p.c1(), p.c2()));
        model.put("cardLabel", p.cards().isEmpty() ? "ALL" : String.join(", ", p.cards()));
        model.put("closedLabel", p.closed() ? "포함" : "미포함");
    }

    private static Long parseMachine(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        try {
            long v = Long.parseLong(raw.strip());
            return v > 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Double parseCoordinate(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        try {
            double v = Double.parseDouble(raw.strip());
            return Double.isFinite(v) ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String plain(Double v) {
        return java.math.BigDecimal.valueOf(v).toPlainString();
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

    /**
     * 쪽 이동 주소. base 가 /search 면 지역·기계도 쿼리에 싣고, /region·/machine 이면 경로가 그 값을 가진다.
     */
    static String url(String base, Params p, int page) {
        boolean search = "/search".equals(base);
        StringBuilder sb = new StringBuilder(base);
        char sep = '?';
        if (p.q() != null) { sb.append(sep).append("q=").append(enc(p.q())); sep = '&'; }
        if (search && p.c1() != null) { sb.append(sep).append("city1=").append(enc(p.c1())); sep = '&'; }
        if (search && p.c2() != null) { sb.append(sep).append("city2=").append(enc(p.c2())); sep = '&'; }
        for (String c : p.cards()) { sb.append(sep).append("card=").append(c); sep = '&'; }
        if (p.closed()) { sb.append(sep).append("closed=1"); sep = '&'; }
        if (search && p.machine() != null) { sb.append(sep).append("machine=").append(p.machine()); sep = '&'; }
        if (p.near()) {
            sb.append(sep).append("sort=near&lat=").append(plain(p.lat())).append("&lng=").append(plain(p.lng()));
            sep = '&';
        }
        if (page > 1) { sb.append(sep).append("page=").append(page); }
        return sb.toString();
    }

    private static String pathSeg(String v) {
        return UriUtils.encodePathSegment(v, StandardCharsets.UTF_8);
    }

    private static String enc(String v) {
        return UriUtils.encode(v, StandardCharsets.UTF_8);
    }

    private static List<PageLink> pageLinks(String base, Params p, int current, int totalPages) {
        List<PageLink> links = new ArrayList<>();
        if (totalPages <= 1) {
            return links;
        }
        if (current > 1) {
            links.add(new PageLink("‹", url(base, p, current - 1), false));
        }
        int from = Math.max(1, current - 2);
        int to = Math.min(totalPages, current + 2);
        if (from > 1) {
            links.add(new PageLink("1", url(base, p, 1), false));
            if (from > 2) links.add(new PageLink("…", null, false));
        }
        for (int i = from; i <= to; i++) {
            links.add(new PageLink(String.valueOf(i), i == current ? null : url(base, p, i), i == current));
        }
        if (to < totalPages) {
            if (to < totalPages - 1) links.add(new PageLink("…", null, false));
            links.add(new PageLink(String.valueOf(totalPages), url(base, p, totalPages), false));
        }
        if (current < totalPages) {
            links.add(new PageLink("›", url(base, p, current + 1), false));
        }
        return links;
    }
}
