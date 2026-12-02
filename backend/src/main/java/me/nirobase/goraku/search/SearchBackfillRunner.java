package me.nirobase.goraku.search;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;

/** 앱 시작 때 비어 있는 검색 칼럼·좌표를 채운다(멱등). 이유는 {@link SearchBackfill} 참고. */
@Component
public class SearchBackfillRunner implements ApplicationRunner {
    private final DataSource dataSource;

    public SearchBackfillRunner(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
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
        }
    }
}
