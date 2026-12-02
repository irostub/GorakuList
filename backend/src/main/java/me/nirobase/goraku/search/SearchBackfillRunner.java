package me.nirobase.goraku.search;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/** 앱 시작 때 비어 있는 검색 칼럼·좌표를 채운다(멱등). 이유는 {@link SearchBackfill} 참고. */
@Component
public class SearchBackfillRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SearchBackfillRunner.class);

    private final DataSource dataSource;

    public SearchBackfillRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection c = dataSource.getConnection()) {
            boolean auto = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                SearchBackfill.fillSearchTexts(c);
                SearchBackfill.fillCoordinates(c);
                c.commit();
            } catch (Exception e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(auto);
            }
        } catch (Exception e) {
            // 검색 칼럼 채우기가 실패해도 앱은 뜬다(메시지에 데이터가 섞일 수 있어 클래스 이름만 남긴다).
            log.error("search backfill failed: {}", e.getClass().getName());
        }
    }
}
