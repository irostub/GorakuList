package me.nirobase.goraku.web;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SiteInfoTest {
    @Test
    void 끝_슬래시를_떼고_호스트를_캐시한다() {
        SiteInfo s = new SiteInfo("https://example.com/");
        assertThat(s.getUrl()).isEqualTo("https://example.com");
        assertThat(s.getHost()).isEqualTo("example.com");
    }

    @Test
    void 잘못된_주소는_시작을_막는다() {
        for (String bad : new String[]{"", "example.com", "ftp://example.com", "https://", "not a url"}) {
            assertThatThrownBy(() -> new SiteInfo(bad)).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
