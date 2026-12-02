package me.nirobase.goraku.web;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** 모든 화면(오류 페이지 포함)에서 ${site.url} 등을 쓸 수 있게 한다. */
@ControllerAdvice
@RequiredArgsConstructor
public class PageAdvice {
    private final SiteInfo siteInfo;

    @ModelAttribute("site")
    public SiteInfo site() {
        return siteInfo;
    }
}
