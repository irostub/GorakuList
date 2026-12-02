package me.nirobase.goraku;

import me.nirobase.goraku.store.StoreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 스모크 테스트: 앱이 뜨고, Flyway V1이 돌고, ddl-auto=validate 가 통과한다.
 * (옛 GorakuDomainApplicationTests.contextLoads, GorakuAdminServerApplicationTests.contextLoads 대신)
 */
@SpringBootTest
@ActiveProfiles("test")
class GorakuApplicationTests {
    @Autowired
    StoreRepository storeRepository;

    @Test
    void 앱이_뜨고_마이그레이션과_스키마_검증을_통과한다() {
        assertThat(storeRepository.count()).isZero();
    }
}
