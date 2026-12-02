package me.nirobase.goraku.web;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.webmvc.autoconfigure.error.BasicErrorController;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** 웹 패키지의 화면과 오류 페이지(BasicErrorController)에서 ${site.url} 등을 쓸 수 있게 한다. */
@ControllerAdvice(basePackageClasses = PageAdvice.class, assignableTypes = BasicErrorController.class)
@RequiredArgsConstructor
public class PageAdvice {
    private final SiteInfo siteInfo;

    @ModelAttribute("site")
    public SiteInfo site() {
        return siteInfo;
    }
}
