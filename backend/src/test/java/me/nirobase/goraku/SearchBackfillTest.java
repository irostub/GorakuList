package me.nirobase.goraku;

import me.nirobase.goraku.migration.V2_1__Backfill_search_text;
import me.nirobase.goraku.migration.V3_1__Backfill_lat_lng;
import me.nirobase.goraku.search.SearchBackfill;
import org.flywaydb.core.api.migration.Context;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Java 마이그레이션(V2_1, V3_1)과 시작 때 채우기가 쓰는 SearchBackfill 을 JDBC 로 만든 행에 돌려 본다(트랜잭션 롤백). */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SearchBackfillTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;

    private Context context(Connection c) {
        Context ctx = Mockito.mock(Context.class);
        Mockito.when(ctx.getConnection()).thenReturn(c);
        return ctx;
    }

    private long store(String name, String address, String lat, String lng) {
        jdbc.update("INSERT INTO store (city1, city2, name, address, isop, latitude, longitude) VALUES (?, ?, ?, ?, TRUE, ?, ?)",
                "서울", "강남구", name, address, lat, lng);
        return jdbc.queryForObject("SELECT id FROM store WHERE name = ?", Long.class, name);
    }

    @Test
    void V2_1은_NULL인_검색_칼럼만_채우고_다시_돌려도_같다() throws Exception {
        long s = store("테스트 Arcade", "가짜로 1", null, null);
        jdbc.update("INSERT INTO machine (ko_name, short_name, en_name, category) VALUES ('비트 스톰', '비스', 'Beat Storm', 'RHYTHM')");
        long keep = store("이미 채움", "x", null, null);
        jdbc.update("UPDATE store SET search_text = 'keep', search_chosung = 'k' WHERE id = ?", keep);

        Connection c = DataSourceUtils.getConnection(dataSource);
        new V2_1__Backfill_search_text().migrate(context(c));

        Map<String, Object> row = jdbc.queryForMap("SELECT search_text, search_chosung FROM store WHERE id = ?", s);
        assertThat(row.get("search_text")).isEqualTo("테스트arcade|가짜로1|서울|강남구");
        assertThat(row.get("search_chosung")).isEqualTo("ㅌㅅㅌarcade|ㄱㅉㄹ1|ㅅㅇ|ㄱㄴㄱ");
        Map<String, Object> m = jdbc.queryForMap("SELECT search_text, search_chosung FROM machine WHERE ko_name = '비트 스톰'");
        assertThat(m.get("search_text")).isEqualTo("비트스톰|비스|beatstorm");
        assertThat(m.get("search_chosung")).isEqualTo("ㅂㅌㅅㅌ|ㅂㅅ|beatstorm");
        assertThat(jdbc.queryForObject("SELECT search_text FROM store WHERE id = ?", String.class, keep)).isEqualTo("keep");

        assertThat(SearchBackfill.fillSearchTexts(c)).isZero();
    }

    @Test
    void V3_1은_파싱되는_한국_범위_좌표만_숫자로_옮기고_나머지_id를_돌려준다() throws Exception {
        long ok = store("좌표 정상", "a", "37.5037", "127.1053");
        long text = store("좌표 문자", "a", "abc", "127.1");
        long far = store("좌표 해외", "a", "35.0", "10.0");
        long none = store("좌표 없음", "a", null, null);

        Connection c = DataSourceUtils.getConnection(dataSource);
        new V3_1__Backfill_lat_lng().migrate(context(c));

        List<Map<String, Object>> rows = jdbc.queryForList("SELECT id, lat, lng FROM store WHERE id IN (?, ?, ?, ?) ORDER BY id", ok, text, far, none);
        assertThat(rows.get(0).get("lat")).isEqualTo(37.5037);
        assertThat(rows.get(0).get("lng")).isEqualTo(127.1053);
        for (int i = 1; i < 4; i++) {
            assertThat(rows.get(i).get("lat")).isNull();
            assertThat(rows.get(i).get("lng")).isNull();
        }
        // 다시 돌리면 변환하지 못한 행의 id 만 남는다(좌표 문자열이 아예 없는 행은 대상이 아니다)
        assertThat(SearchBackfill.fillCoordinates(c)).containsExactly(text, far);
        // 문자열 칼럼은 그대로
        assertThat(jdbc.queryForObject("SELECT latitude FROM store WHERE id = ?", String.class, text)).isEqualTo("abc");
    }

    @Test
    void flyway_이력에_Java_마이그레이션_2_1과_3_1이_성공으로_남는다() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT version, success FROM flyway_schema_history WHERE version IN ('2.1', '3.1') ORDER BY version");
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).get("version")).isEqualTo("2.1");
        assertThat(rows.get(1).get("version")).isEqualTo("3.1");
        assertThat(rows).allSatisfy(r -> assertThat(r.get("success")).isEqualTo(true));
    }
}
