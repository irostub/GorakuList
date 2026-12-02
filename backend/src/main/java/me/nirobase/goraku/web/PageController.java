package me.nirobase.goraku.web;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.nirobase.goraku.cs.CsRequest;
import me.nirobase.goraku.cs.CsService;
import me.nirobase.goraku.cs.discord.DiscordService;
import me.nirobase.goraku.cs.discord.ImageType;
import me.nirobase.goraku.store.StoreDto;
import me.nirobase.goraku.store.StoreNotFoundException;
import me.nirobase.goraku.store.StoreService;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** 홈, 가게 상세, 고객문의, 약관 화면. */
@Slf4j
@Controller
@RequiredArgsConstructor
public class PageController {
    private static final int MAX_EMAIL = 200;
    private static final int MAX_CONTENT = 1500;
    private static final int MAX_TYPE = 50;

    private final StoreService storeService;
    private final CsService csService;
    private final SiteInfo site;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("seo", new Seo("Goraku :: 한국 오락실 리스트", SiteInfo.DEFAULT_DESCRIPTION,
                SiteInfo.DEFAULT_KEYWORDS, SiteInfo.INDEX, site.abs("/"),
                site.abs("/img/logo_open_graph.png"), site.getHost(), null));
        return "home";
    }

    @GetMapping("/store/{id:\\d{1,18}}")
    public ModelAndView store(@PathVariable long id) {
        StoreDto store;
        try {
            store = storeService.getStoreDetail(id);
        } catch (StoreNotFoundException e) {
            return notFound();
        }
        ModelAndView mav = new ModelAndView("store");
        String thumbnail = SafeUrls.http(store.getThumbnail());
        String address = StringUtils.hasText(store.getAddress()) ? store.getAddress() : null;
        mav.addObject("store", store);
        mav.addObject("seo", site.seo(store.getName() + " | Goraku",
                address != null ? address : SiteInfo.DEFAULT_DESCRIPTION,
                "오락실, 가게," + nullToEmpty(store.getCity1()) + "," + nullToEmpty(store.getCity2()),
                SiteInfo.INDEX, "/store/" + store.getId(), thumbnail, JsonLd.store(store, site.getUrl())));
        mav.addObject("thumbnail", thumbnail);
        mav.addObject("uptime", StringUtils.hasText(store.getUptime()) ? store.getUptime() : null);
        mav.addObject("address", address);
        mav.addObject("kakaoUrl", kakaoUrl(store));
        mav.addObject("contact", StringUtils.hasText(store.getContact()) ? store.getContact() : null);
        mav.addObject("website", StringUtils.hasText(store.getWebsite()) ? store.getWebsite() : null);
        mav.addObject("websiteUrl", SafeUrls.http(store.getWebsite()));
        mav.addObject("twitter", StringUtils.hasText(store.getTwitter()) ? store.getTwitter() : null);
        mav.addObject("twitterHandle", SafeUrls.twitterHandle(store.getTwitter()));
        mav.addObject("hasNetwork", store.getNetworkType() != null);
        mav.addObject("cards", StoreCard.cards(store.getNetworkType()));
        return mav;
    }

    @ExceptionHandler(StoreNotFoundException.class)
    public ModelAndView storeNotFound() {
        return notFound();
    }

    private ModelAndView notFound() {
        ModelAndView mav = new ModelAndView("error/404");
        mav.setStatus(HttpStatus.NOT_FOUND);
        return mav;
    }

    /** 예전 화면과 같은 카카오맵 길찾기 링크. 좌표가 없으면 링크를 만들지 않는다. */
    static String kakaoUrl(StoreDto store) {
        if (JsonLd.number(store.getLatitude()) == null || JsonLd.number(store.getLongitude()) == null
                || !StringUtils.hasText(store.getName())) {
            return null;
        }
        return "https://map.kakao.com/link/to/" + UriUtils.encodePathSegment(store.getName(), StandardCharsets.UTF_8)
                + "," + store.getLatitude().trim() + "," + store.getLongitude().trim();
    }

    @GetMapping("/cs")
    public String cs(Model model) {
        csPage(model);
        return "cs";
    }

    /** JS 없이 폼을 그대로 제출했을 때(JS가 켜져 있으면 /api/v1/cs 로 보낸다). */
    @PostMapping(value = "/cs", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ModelAndView csSubmit(@RequestParam(required = false) String email,
                                 @RequestParam(required = false) String cstype,
                                 @RequestParam(required = false) String content,
                                 @RequestParam(required = false) MultipartFile image) {
        ModelAndView mav = new ModelAndView("cs");
        csPage(mav.getModel());
        mav.addObject("formEmail", email);
        mav.addObject("formType", cstype);
        mav.addObject("formContent", content);
        if (!StringUtils.hasText(email) || !StringUtils.hasText(cstype) || !StringUtils.hasText(content)
                || email.length() > MAX_EMAIL || cstype.length() > MAX_TYPE || content.length() > MAX_CONTENT) {
            return csResult(mav, HttpStatus.BAD_REQUEST);
        }
        DiscordService.Attachment attachment = null;
        if (image != null && !image.isEmpty()) {
            try {
                byte[] bytes = image.getBytes();
                String type = ImageType.validate(image.getContentType(), bytes).orElse(null);
                if (type == null) {
                    return csResult(mav, HttpStatus.BAD_REQUEST);
                }
                attachment = new DiscordService.Attachment(bytes, type);
            } catch (IOException e) {
                log.error("image get error");
                return csResult(mav, HttpStatus.BAD_REQUEST);
            }
        }
        CsRequest request = new CsRequest();
        request.setEmail(email);
        request.setCstype(cstype);
        request.setContent(content);
        HttpStatusCode status = csService.sendCsRequest(request, attachment);
        if (status.is2xxSuccessful()) { // 성공하면 입력을 비운다
            mav.addObject("formEmail", null);
            mav.addObject("formType", null);
            mav.addObject("formContent", null);
        }
        return csResult(mav, status);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView csTooLarge() {
        ModelAndView mav = new ModelAndView("cs");
        csPage(mav.getModel());
        return csResult(mav, HttpStatus.PAYLOAD_TOO_LARGE);
    }

    private ModelAndView csResult(ModelAndView mav, HttpStatusCode status) {
        boolean ok = status.is2xxSuccessful();
        mav.addObject("csDone", ok);
        mav.addObject("csError", !ok);
        mav.setStatus(ok ? HttpStatus.OK : HttpStatus.valueOf(status.value() >= 500 ? 502 : status.value()));
        return mav;
    }

    private void csPage(Model model) {
        model.addAttribute("seo", site.seo("문의 | Goraku", SiteInfo.NOINDEX, "/cs"));
    }

    private void csPage(java.util.Map<String, Object> model) {
        model.put("seo", site.seo("문의 | Goraku", SiteInfo.NOINDEX, "/cs"));
    }

    @GetMapping("/policies/privacy")
    public String privacy(Model model) {
        model.addAttribute("seo", site.seo("개인정보취급방침 | Goraku", SiteInfo.NOINDEX, "/policies/privacy"));
        return "policies/privacy";
    }

    @GetMapping("/policies/toc")
    public String toc(Model model) {
        model.addAttribute("seo", site.seo("이용 약관 | Goraku", SiteInfo.NOINDEX, "/policies/toc"));
        return "policies/toc";
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
