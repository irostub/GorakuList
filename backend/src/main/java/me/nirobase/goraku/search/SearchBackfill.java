package me.nirobase.goraku.search;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 검색 칼럼 채우기(JDBC, 멱등). 비어 있는(NULL) 행만 채운다.
 * Flyway Java 마이그레이션(V2_1, V3_1)과 앱 시작 때 모두 쓴다. 시작 때도 도는 이유:
 * 운영 전환에서 마이그레이션 뒤에 pg_dump --data-only 로 데이터를 넣으면 마이그레이션 시점에는 테이블이 비어 있다.
 */
public final class SearchBackfill {
    private static final Logger log = LoggerFactory.getLogger(SearchBackfill.class);
    private static final int MAX_LOGGED_IDS = 200;

    private SearchBackfill() {
    }

    /** search_text / search_chosung 이 NULL 인 가게·기계를 채운다. 채운 행 수를 돌려준다. */
    public static int fillSearchTexts(Connection c) throws SQLException {
        int n = 0;
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, name, address, city1, city2 FROM store WHERE search_text IS NULL ORDER BY id");
             PreparedStatement up = c.prepareStatement("UPDATE store SET search_text = ?, search_chosung = ? WHERE id = ?")) {
            while (rs.next()) {
                String text = SearchText.store(rs.getString(2), rs.getString(3), rs.getString(4), rs.getString(5));
                up.setString(1, text);
                up.setString(2, SearchText.chosung(text));
                up.setLong(3, rs.getLong(1));
                up.addBatch();
                n++;
            }
            if (n > 0) up.executeBatch();
        }
        int m = 0;
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, ko_name, short_name, en_name FROM machine WHERE search_text IS NULL ORDER BY id");
             PreparedStatement up = c.prepareStatement("UPDATE machine SET search_text = ?, search_chosung = ? WHERE id = ?")) {
            while (rs.next()) {
                String text = SearchText.machine(rs.getString(2), rs.getString(3), rs.getString(4));
                up.setString(1, text);
                up.setString(2, SearchText.chosung(text));
                up.setLong(3, rs.getLong(1));
                up.addBatch();
                m++;
            }
            if (m > 0) up.executeBatch();
        }
        if (n + m > 0) {
            log.info("search columns filled: stores={}, machines={}", n, m);
        }
        return n + m;
    }

    /**
     * 문자열 latitude/longitude 를 lat/lng 로 옮긴다(lat 또는 lng 가 NULL 이고 문자열이 있는 행만).
     * 변환하지 못한 행의 id 를 돌려준다(로그에는 id 만 남긴다).
     */
    public static List<Long> fillCoordinates(Connection c) throws SQLException {
        List<Long> left = new ArrayList<>();
        int filled = 0;
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT id, latitude, longitude FROM store WHERE (lat IS NULL OR lng IS NULL)"
                     + " AND (latitude IS NOT NULL OR longitude IS NOT NULL) ORDER BY id");
             PreparedStatement up = c.prepareStatement("UPDATE store SET lat = ?, lng = ? WHERE id = ?")) {
            while (rs.next()) {
                Double lat = Coordinates.parseLat(rs.getString(2));
                Double lng = Coordinates.parseLng(rs.getString(3));
                if (lat == null || lng == null) {
                    left.add(rs.getLong(1));
                    continue;
                }
                up.setDouble(1, lat);
                up.setDouble(2, lng);
                up.setLong(3, rs.getLong(1));
                up.addBatch();
                filled++;
            }
            if (filled > 0) up.executeBatch();
        }
        if (filled > 0 || !left.isEmpty()) {
            log.info("store coordinates filled: {}, left NULL (unparseable or outside Korea): {}", filled, left.size());
            if (!left.isEmpty()) {
                log.info("store ids left NULL: {}{}", left.subList(0, Math.min(left.size(), MAX_LOGGED_IDS)),
                        left.size() > MAX_LOGGED_IDS ? " ..." : "");
            }
        }
        return left;
    }
}
