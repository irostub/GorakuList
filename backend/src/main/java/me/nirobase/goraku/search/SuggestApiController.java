package me.nirobase.goraku.search;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequiredArgsConstructor
@RestController
public class SuggestApiController {
    private final SuggestService suggestService;

    /** 자동완성: 가게·기계 후보 최대 10개. q 가 비었거나 50자를 넘으면 빈 배열. */
    @GetMapping("/api/v1/suggest")
    public List<SuggestItem> suggest(@RequestParam(required = false, defaultValue = "") String q) {
        return suggestService.suggest(q);
    }
}
