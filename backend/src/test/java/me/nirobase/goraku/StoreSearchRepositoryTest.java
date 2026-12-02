package me.nirobase.goraku;

import jakarta.persistence.EntityManager;
import me.nirobase.goraku.store.Store;
import me.nirobase.goraku.store.StoreSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 가게 검색 쿼리(예전 QueryDSL 구현을 JPQL로 옮긴 것)가 같은 조건·정렬로 동작하는지 정확한 값으로 확인한다.
 * 옛 StoreRepositorySupportTest.랜덤스토어 를 포함한다.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StoreSearchRepositoryTest {
    @Autowired
    EntityManager em;
    @Autowired
    StoreSearchRepository repository;

    TestFixtures f;

    @BeforeEach
    void init() {
        f = TestFixtures.persist(em);
    }

    private static List<String> names(Page<Store> page) {
        return page.getContent().stream().map(Store::getName).toList();
    }

    private Page<Store> keyword(String keyword, Boolean isOp) {
        return repository.findByKeyword(PageRequest.of(0, 30), keyword, null, null, null, null, null, null, null, isOp, null, null);
    }

    @Test
    void 랜덤스토어는_기계가_있는_가게만_고른다() {
        for (int i = 0; i < 10; i++) {
            Optional<Store> random = repository.findRandom();
            assertThat(random).isPresent();
            assertThat(random.get().getName()).isIn("테스트 오락실 A", "테스트 오락실 B", "테스트 오락실 C");
            assertThat(random.get().getMachines()).isNotEmpty();
        }
    }

    @Test
    void 통합검색은_키워드가_없으면_기계가_없는_가게도_id순으로_보여준다() {
        Page<Store> page = keyword(null, true);
        assertThat(names(page)).containsExactly("테스트 오락실 A", "테스트 오락실 B", "테스트 오락실 D");
        assertThat(page.getTotalElements()).isEqualTo(3);
    }

    @Test
    void 통합검색은_영업중_조건이_null이면_닫힌_가게도_포함한다() {
        assertThat(names(keyword(null, null))).hasSize(4);
        assertThat(names(keyword(null, false))).containsExactly("테스트 오락실 C");
    }

    @Test
    void 통합검색은_기계_이름으로_찾고_한_가게가_중복으로_나오지_않는다() {
        assertThat(names(keyword("리듬", null))).containsExactly("테스트 오락실 A", "테스트 오락실 C");
        assertThat(names(keyword("test fight", null))).containsExactly("테스트 오락실 B");
    }

    @Test
    void 통합검색은_가게_이름과_지역으로도_찾는다() {
        assertThat(names(keyword("오락실 b", null))).containsExactly("테스트 오락실 B");
        assertThat(names(keyword("경기남부", null))).containsExactly("테스트 오락실 C");
        assertThat(names(keyword("서울", null))).containsExactly("테스트 오락실 A", "테스트 오락실 B", "테스트 오락실 D");
        assertThat(names(keyword("없는이름", null))).isEmpty();
    }

    @Test
    void 지역_필터는_정확히_일치해야_한다() {
        Page<Store> page = repository.findByKeyword(PageRequest.of(0, 30), null, "서울", "테스트구",
                null, null, null, null, null, null, null, null);
        assertThat(names(page)).containsExactly("테스트 오락실 A", "테스트 오락실 D");
    }

    @Test
    void 카드_필터는_해당_카드가_있거나_정보가_없는_가게를_보여준다() {
        // K=true -> k가 true이거나 null: A(true), C(true), D(정보 없음). B는 k=false라 빠진다.
        Page<Store> page = repository.findByKeyword(PageRequest.of(0, 30), null, null, null,
                true, null, null, null, null, null, null, null);
        assertThat(names(page)).containsExactly("테스트 오락실 A", "테스트 오락실 C", "테스트 오락실 D");
    }

    @Test
    void 좌표를_주면_가까운_순으로_정렬하고_좌표_없는_가게는_뒤로_간다() {
        Page<Store> page = repository.findByKeyword(PageRequest.of(0, 30), null, null, null,
                null, null, null, null, null, true, 37.5101, 127.0101);
        assertThat(names(page)).containsExactly("테스트 오락실 B", "테스트 오락실 A", "테스트 오락실 D");
    }

    @Test
    void 페이지_이동과_전체_개수() {
        Page<Store> page = repository.findByKeyword(PageRequest.of(1, 1), null, null, null,
                null, null, null, null, null, null, null, null);
        assertThat(names(page)).containsExactly("테스트 오락실 B");
        assertThat(page.getTotalElements()).isEqualTo(4);
        assertThat(page.getTotalPages()).isEqualTo(4);
    }

    @Test
    void 기계_검색은_기계가_없는_가게를_제외한다() {
        Page<Store> all = repository.findByMachine(PageRequest.of(0, 30), null, null, null,
                null, null, null, null, null, null, null, null);
        assertThat(names(all)).containsExactly("테스트 오락실 A", "테스트 오락실 B", "테스트 오락실 C");

        Page<Store> fight = repository.findByMachine(PageRequest.of(0, 30), "격투", null, null,
                null, null, null, null, null, null, null, null);
        assertThat(names(fight)).containsExactly("테스트 오락실 B");
    }
}
