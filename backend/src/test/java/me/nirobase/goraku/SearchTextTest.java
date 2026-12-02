package me.nirobase.goraku;

import me.nirobase.goraku.search.Coordinates;
import me.nirobase.goraku.search.SearchText;
import org.junit.jupiter.api.Test;

import java.text.Normalizer;

import static org.assertj.core.api.Assertions.assertThat;

class SearchTextTest {
    @Test
    void 정규화는_소문자_공백_기호를_없애고_한글_영문_숫자만_남긴다() {
        assertThat(SearchText.normalize("Test Rhythm-1 (테스트)  오락실!")).isEqualTo("testrhythm1테스트오락실");
        assertThat(SearchText.normalize(null)).isEmpty();
        assertThat(SearchText.normalize(" - ! ")).isEmpty();
    }

    @Test
    void 정규화는_NFC로_합친다() {
        String decomposed = Normalizer.normalize("한글", Normalizer.Form.NFD);
        assertThat(decomposed).isNotEqualTo("한글");
        assertThat(SearchText.normalize(decomposed)).isEqualTo("한글");
    }

    @Test
    void 가게_기계_텍스트는_각_값을_정규화해_이어_붙인다() {
        assertThat(SearchText.store("별빛 Arcade", "서울 강남구 1-2", "서울", null)).isEqualTo("별빛arcade|서울강남구12|서울");
        assertThat(SearchText.machine("비트 스톰", null, "Beat Storm")).isEqualTo("비트스톰|beatstorm");
    }

    @Test
    void 정규화는_NFKC로_전각을_접고_초성_자모는_그대로_둔다() {
        assertThat(SearchText.normalize("ＡＢＣ１２３ ｔｅｓｔ")).isEqualTo("abc123test");
        assertThat(SearchText.normalize("ㅌㅅ")).isEqualTo("ㅌㅅ");
        assertThat(SearchText.isChosungOnly(SearchText.normalize("ㅌㅅ"))).isTrue();
        assertThat(SearchText.normalize("ㅌㅅ트 Ｔ")).isEqualTo("ㅌㅅ트t");
    }

    @Test
    void 필드_사이에_구분자가_들어가고_초성도_구분자를_유지한다() {
        String text = SearchText.store("가실", "서울 길", "서울", "");
        assertThat(text).isEqualTo("가실|서울길|서울");
        assertThat(text).doesNotContain("실서울");
        assertThat(SearchText.chosung(text)).isEqualTo("ㄱㅅ|ㅅㅇㄱ|ㅅㅇ");
        assertThat(SearchText.normalize("a|b")).isEqualTo("ab"); // 검색어에는 구분자가 남지 않는다
    }

    @Test
    void 초성은_한글_음절만_초성으로_바꾸고_나머지는_그대로_둔다() {
        assertThat(SearchText.chosung("테스트오락실")).isEqualTo("ㅌㅅㅌㅇㄹㅅ");
        assertThat(SearchText.chosung("까치뛰어rhythm2")).isEqualTo("ㄲㅊㄸㅇrhythm2");
        assertThat(SearchText.chosung("ㅌㅅ트")).isEqualTo("ㅌㅅㅌ");
        assertThat(SearchText.chosung("")).isEmpty();
    }

    @Test
    void 초성만_있는_검색어를_구별한다() {
        assertThat(SearchText.isChosungOnly("ㅌㄷ")).isTrue();
        assertThat(SearchText.isChosungOnly("ㅌㄷ트")).isFalse();
        assertThat(SearchText.isChosungOnly("ㅌd")).isFalse();
        assertThat(SearchText.isChosungOnly("")).isFalse();
        assertThat(SearchText.isChosungOnly("ㅏ")).isFalse();
    }

    @Test
    void 좌표는_한국_범위_안의_숫자만_받는다() {
        assertThat(Coordinates.parseLat(" 37.5 ")).isEqualTo(37.5);
        assertThat(Coordinates.parseLng("127.03")).isEqualTo(127.03);
        assertThat(Coordinates.parseLat("abc")).isNull();
        assertThat(Coordinates.parseLat("0")).isNull();
        assertThat(Coordinates.parseLng("200")).isNull();
        assertThat(Coordinates.parseLat("NaN")).isNull();
        assertThat(Coordinates.parseLat(null)).isNull();
    }
}
