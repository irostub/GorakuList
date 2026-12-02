package me.nirobase.goraku.search;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 자동완성. 검색과 같은 정규화·초성 규칙. 후보 순서: 이름이 맞는 가게 &gt; 기계 &gt; 주소·지역만 맞는 가게, 같으면 이름순.
 * 영업 중인 가게만 보여 준다. 최대 {@value #LIMIT}개.
 */
@Service
@Transactional(readOnly = true)
public class SuggestService {
    public static final int LIMIT = 10;
    public static final int MAX_QUERY = 50;
    private static final int CANDIDATES = 200;

    @PersistenceContext
    private EntityManager em;

    public List<SuggestItem> suggest(String q) {
        if (!StringUtils.hasText(q) || q.length() > MAX_QUERY) {
            return List.of();
        }
        String nq = SearchText.normalize(q);
        if (nq.isEmpty()) {
            return List.of();
        }
        boolean chosung = SearchText.isChosungOnly(nq);
        String column = chosung ? "searchChosung" : "searchText";
        String like = "%" + nq + "%";

        record Ranked(int rank, String label, SuggestItem item) {
        }
        List<Ranked> all = new ArrayList<>();

        List<Object[]> stores = em.createQuery("select s.id, s.name, s.address from Store s where s.isop = true and s."
                        + column + " like :like order by s.name, s.id", Object[].class)
                .setParameter("like", like).setMaxResults(CANDIDATES).getResultList();
        for (Object[] r : stores) {
            String name = (String) r[1];
            String normName = SearchText.normalize(name);
            boolean nameMatch = (chosung ? SearchText.chosung(normName) : normName).contains(nq);
            String label = name == null ? "" : name;
            all.add(new Ranked(nameMatch ? 0 : 2, label, new SuggestItem("store", (Long) r[0], label, (String) r[2])));
        }

        List<Object[]> machines = em.createQuery("select m.id, m.koName, m.enName, m.shortName from Machine m where m."
                        + column + " like :like order by m.koName, m.id", Object[].class)
                .setParameter("like", like).setMaxResults(CANDIDATES).getResultList();
        for (Object[] r : machines) {
            String ko = (String) r[1];
            String sub = StringUtils.hasText((String) r[2]) ? (String) r[2] : (String) r[3];
            all.add(new Ranked(1, ko, new SuggestItem("machine", (Long) r[0], ko, sub)));
        }

        all.sort(Comparator.comparingInt(Ranked::rank).thenComparing(Ranked::label)
                .thenComparing(r -> r.item().type()).thenComparing(r -> r.item().id()));
        return all.stream().limit(LIMIT).map(Ranked::item).toList();
    }
}
