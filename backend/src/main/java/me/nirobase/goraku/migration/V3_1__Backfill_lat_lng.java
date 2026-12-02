package me.nirobase.goraku.migration;

import me.nirobase.goraku.search.SearchBackfill;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** V3 가 만든 lat / lng 를 문자열 좌표에서 채운다. 변환하지 못한 행은 NULL 로 두고 id 만 로그에 남긴다. */
public class V3_1__Backfill_lat_lng extends BaseJavaMigration {
    @Override
    public void migrate(Context context) throws Exception {
        SearchBackfill.fillCoordinates(context.getConnection());
    }
}
