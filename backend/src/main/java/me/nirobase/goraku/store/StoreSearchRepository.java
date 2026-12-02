package me.nirobase.goraku.store;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import me.nirobase.goraku.search.Coordinates;
import me.nirobase.goraku.search.SearchText;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 가게 검색 쿼리(JPQL).
 *
 * <p>선택: 조건에 맞는 가게를 JPQL 로 모두 가져온 뒤(조인 없이 exists 서브쿼리만 사용, H2·PostgreSQL 공통)
 * 순위·거리 정렬과 쪽 나누기는 앱에서 한다. 가게 수가 수천 이하라 충분하고, "이름 일치"는 이름만의 정규화 칼럼이 없어
 * SQL CASE 로 쓰기 어렵기 때문이다. 결과는 {@code StoreService} 에서 10분 캐시한다.
 * 순위: 가게 이름 일치(0) &gt; 기계 일치(1) &gt; 주소·지역 일치(2), 같으면 이름순, 그다음 id. 키워드가 없으면 이름순.
 * 거리 정렬(위도·경도가 유효할 때): 하버사인 거리순, 좌표 없는 가게는 맨 뒤(이름순).
 */
@Repository
@Transactional(readOnly = true)
public class StoreSearchRepository {
    @PersistenceContext
    private EntityManager em;

    private final StoreRepository storeRepository;

    public StoreSearchRepository(StoreRepository storeRepository) {
        this.storeRepository = storeRepository;
    }

    public Page<Store> findByKeyword(Pageable pageable, String keyword,
                                     String city1, String city2,
                                     Boolean cardK, Boolean cardN, Boolean cardS, Boolean cardT, Boolean cardA,
                                     Boolean isOp, Double latitude, Double longitude) {
        return findByKeyword(pageable, keyword, city1, city2, cardK, cardN, cardS, cardT, cardA, isOp, null, latitude, longitude);
    }

    /**
     * 통합 검색. keyword 는 정규화(소문자·공백/기호 제거) 후 가게(이름+주소+지역)나 기계(한/약칭/영문)의 search_text 에
     * 포함되면 맞는다. 정규화한 keyword 가 전부 초성(ㄱ-ㅎ)이면 search_chosung 으로 찾는다.
     * machineId 는 그 기계 또는 그 하위 기계(parent)를 가진 가게만. 위도·경도가 둘 다 유효하면 거리순.
     */
    public Page<Store> findByKeyword(Pageable pageable, String keyword,
                                     String city1, String city2,
                                     Boolean cardK, Boolean cardN, Boolean cardS, Boolean cardT, Boolean cardA,
                                     Boolean isOp, Long machineId, Double latitude, Double longitude) {
        String nq = SearchText.normalize(keyword);
        boolean hasKeyword = !nq.isEmpty();
        boolean chosung = hasKeyword && SearchText.isChosungOnly(nq);
        String column = chosung ? "searchChosung" : "searchText";

        Query q = new Query();
        String like = null;
        if (hasKeyword) {
            like = q.param("%" + nq + "%");
            q.and("(s." + column + " like :" + like
                    + " or exists (select 1 from StoreMachine sm join sm.machine m where sm.store = s and m." + column + " like :" + like + "))");
        }
        commonFilters(q, city1, city2, cardK, cardN, cardS, cardT, cardA, isOp);
        if (machineId != null) {
            String id = q.param(machineId);
            q.and("exists (select 1 from StoreMachine sm2 join sm2.machine m2 where sm2.store = s"
                    + " and (m2.id = :" + id + " or m2.parent.id = :" + id + "))");
        }

        TypedQuery<Store> select = em.createQuery("select s from Store s" + q.where(), Store.class);
        q.params.forEach(select::setParameter);
        List<Store> stores = new ArrayList<>(select.getResultList());

        boolean near = Coordinates.validLat(latitude) && Coordinates.validLng(longitude);
        if (near) {
            sortByDistance(latitude, longitude, stores);
        } else {
            Set<Long> machineMatched = hasKeyword ? machineMatchedStoreIds(column, like, q) : Set.of();
            sortByRank(stores, nq, chosung, machineMatched);
        }

        int from = (int) Math.min(pageable.getOffset(), stores.size());
        int to = Math.min(from + pageable.getPageSize(), stores.size());
        return new PageImpl<>(new ArrayList<>(stores.subList(from, to)), pageable, stores.size());
    }

    private Set<Long> machineMatchedStoreIds(String column, String likeParam, Query q) {
        TypedQuery<Long> mq = em.createQuery("select sm.store.id from StoreMachine sm join sm.machine m where m." + column
                + " like :" + likeParam, Long.class);
        mq.setParameter(likeParam, q.params.get(likeParam));
        return new HashSet<>(mq.getResultList());
    }

    /** 기계가 하나 이상 있는 가게 중 무작위 하나(기계 목록까지 로딩). */
    public Optional<Store> findRandom() {
        List<Long> ids = em.createQuery(
                        "select s.id from Store s where exists (select 1 from StoreMachine sm where sm.store = s) order by random()",
                        Long.class)
                .setMaxResults(1)
                .getResultList();
        if (ids.isEmpty()) {
            return Optional.empty();
        }
        return storeRepository.findAllRelationById(ids.get(0));
    }

    private void commonFilters(Query q, String city1, String city2,
                               Boolean cardK, Boolean cardN, Boolean cardS, Boolean cardT, Boolean cardA,
                               Boolean isOp) {
        if (StringUtils.hasText(city1)) {
            q.and("s.city1 = :" + q.param(city1));
        }
        if (StringUtils.hasText(city2)) {
            q.and("s.city2 = :" + q.param(city2));
        }
        String card = cardFilter(q, cardK, cardN, cardS, cardT, cardA);
        if (card != null) {
            q.and(card);
        }
        if (isOp != null) {
            q.and("s.isop = :" + q.param(isOp));
        }
    }

    /** 예전 동작 그대로: 값이 있는 카드마다 (칼럼 = 값 or 칼럼 is null)을 만들고 전체를 or로 묶는다. */
    private String cardFilter(Query q, Boolean k, Boolean n, Boolean s, Boolean t, Boolean a) {
        List<String> parts = new ArrayList<>();
        addCard(parts, q, "k", k);
        addCard(parts, q, "n", n);
        addCard(parts, q, "s", s);
        addCard(parts, q, "t", t);
        addCard(parts, q, "a", a);
        return parts.isEmpty() ? null : "(" + String.join(" or ", parts) + ")";
    }

    private void addCard(List<String> parts, Query q, String column, Boolean value) {
        if (value != null) {
            String path = "s.networkType." + column;
            parts.add(path + " = :" + q.param(value) + " or " + path + " is null");
        }
    }

    static void sortByRank(List<Store> stores, String nq, boolean chosung, Set<Long> machineMatched) {
        Map<Long, Integer> rank = new HashMap<>();
        for (Store st : stores) {
            rank.put(st.getId(), rankOf(st, nq, chosung, machineMatched));
        }
        stores.sort(Comparator.<Store, Integer>comparing(st -> rank.get(st.getId()))
                .thenComparing(Store::getName, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Store::getId));
    }

    private static int rankOf(Store st, String nq, boolean chosung, Set<Long> machineMatched) {
        if (nq.isEmpty()) {
            return 0;
        }
        String name = SearchText.normalize(st.getName());
        if ((chosung ? SearchText.chosung(name) : name).contains(nq)) {
            return 0;
        }
        return machineMatched.contains(st.getId()) ? 1 : 2;
    }

    /** 거리(km) 오름차순, 좌표 없는 가게는 맨 뒤. 같으면 이름순, id순. */
    static void sortByDistance(double latitude, double longitude, List<Store> stores) {
        Map<Long, Double> distances = new HashMap<>();
        for (Store st : stores) {
            distances.put(st.getId(), st.getLat() == null || st.getLng() == null ? null
                    : CoordinateUtils.haversineKm(latitude, longitude, st.getLat(), st.getLng()));
        }
        stores.sort(Comparator.<Store, Double>comparing(st -> distances.get(st.getId()), Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Store::getName, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Store::getId));
    }

    /** JPQL 조각과 바인딩 값을 모으는 작은 도우미. */
    private static class Query {
        final Map<String, Object> params = new HashMap<>();
        private final List<String> conditions = new ArrayList<>();

        String param(Object value) {
            String name = "p" + params.size();
            params.put(name, value);
            return name;
        }

        void and(String condition) {
            conditions.add(condition);
        }

        String where() {
            return conditions.isEmpty() ? "" : " where " + String.join(" and ", conditions);
        }
    }
}
