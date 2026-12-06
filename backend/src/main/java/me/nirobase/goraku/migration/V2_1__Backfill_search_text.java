package me.nirobase.goraku.migration;

import me.nirobase.goraku.search.SearchBackfill;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** V2 가 만든 search_text / search_chosung 을 기존 행에 채운다(한글 초성 추출은 SQL 로 옮길 수 없어 Java). */
public class V2_1__Backfill_search_text extends BaseJavaMigration {
    @Override
    public void migrate(Context context) throws Exception {
        SearchBackfill.fillSearchTexts(context.getConnection());
    }
}
