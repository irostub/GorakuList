package me.nirobase.goraku.store;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 가게 검색 쿼리. 예전 QueryDSL 구현을 JPQL로 옮겼다(조건·정렬은 그대로).
 * 3단계에서 검색을 새로 만들 때 이 클래스를 바꾼다.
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

    /** 기계 이름으로 가게를 찾는다. 기계가 하나도 없는 가게는 나오지 않는다(inner join). */
    public Page<Store> findByMachine(Pageable pageable, String machineName,
                                     String city1, String city2,
                                     Boolean cardK, Boolean cardN, Boolean cardS, Boolean cardT, Boolean cardA,
                                     Boolean isOp, Double latitude, Double longitude) {
        Query q = new Query("from Store s join s.machines sm join sm.machine m");
        if (StringUtils.hasText(machineName)) {
            q.and(machineMatch(q, machineName));
        }
        commonFilters(q, city1, city2, cardK, cardN, cardS, cardT, cardA, isOp);
        return execute(q, pageable, latitude, longitude);
    }

    /** 통합 검색: 기계 이름·가게 이름·지역(city1/city2 정확히 일치) 중 하나라도 맞으면 나온다. */
    public Page<Store> findByKeyword(Pageable pageable, String keyword,
                                     String city1, String city2,
                                     Boolean cardK, Boolean cardN, Boolean cardS, Boolean cardT, Boolean cardA,
                                     Boolean isOp, Double latitude, Double longitude) {
        Query q = new Query("from Store s left join s.machines sm left join sm.machine m");
        if (StringUtils.hasText(keyword)) {
            String like = q.param("%" + keyword.toUpperCase() + "%");
            String exact = q.param(keyword);
            q.and("(" + machineMatch(like) + " or upper(s.name) like :" + like
                    + " or s.city1 = :" + exact + " or s.city2 = :" + exact + ")");
        }
        commonFilters(q, city1, city2, cardK, cardN, cardS, cardT, cardA, isOp);
        return execute(q, pageable, latitude, longitude);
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

    private Page<Store> execute(Query q, Pageable pageable, Double latitude, Double longitude) {
        TypedQuery<Store> select = em.createQuery(
                "select distinct s " + q.from + q.where() + " order by s.id asc", Store.class);
        q.params.forEach(select::setParameter);
        List<Store> contents = new ArrayList<>(select
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList());

        TypedQuery<Long> count = em.createQuery("select count(distinct s) " + q.from + q.where(), Long.class);
        q.params.forEach(count::setParameter);

        sortByDistance(latitude, longitude, contents);
        return new PageImpl<>(contents, pageable, count.getSingleResult());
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

    private String machineMatch(Query q, String keyword) {
        return "(" + machineMatch(q.param("%" + keyword.toUpperCase() + "%")) + ")";
    }

    private String machineMatch(String likeParam) {
        return "upper(m.enName) like :" + likeParam
                + " or upper(m.koName) like :" + likeParam
                + " or upper(m.shortName) like :" + likeParam;
    }

    /** 좌표가 없거나 숫자가 아닌 가게는 맨 뒤로 보낸다. */
    static void sortByDistance(Double latitude, Double longitude, List<Store> contents) {
        if (latitude == null || longitude == null) {
            return;
        }
        Map<Store, Double> distances = new HashMap<>();
        for (Store store : contents) {
            distances.put(store, distanceOf(latitude, longitude, store));
        }
        contents.sort(Comparator.comparing(distances::get, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    private static Double distanceOf(double latitude, double longitude, Store store) {
        if (!store.isSetCoordinates()) {
            return null;
        }
        try {
            double d = CoordinateUtils.distance(latitude, longitude,
                    Double.parseDouble(store.getLatitude()), Double.parseDouble(store.getLongitude()), "");
            return Double.isNaN(d) ? null : Math.abs(d);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** JPQL 조각과 바인딩 값을 모으는 작은 도우미. */
    private static class Query {
        final String from;
        final Map<String, Object> params = new HashMap<>();
        private final List<String> conditions = new ArrayList<>();

        Query(String from) {
            this.from = from;
        }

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
