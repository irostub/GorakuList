package me.nirobase.goraku;

import jakarta.persistence.EntityManager;
import me.nirobase.goraku.machine.Category;
import me.nirobase.goraku.machine.Machine;
import me.nirobase.goraku.store.NetworkType;
import me.nirobase.goraku.store.Store;
import me.nirobase.goraku.store.StoreMachine;

import java.util.ArrayList;

/**
 * 테스트용 가짜 데이터.
 * <pre>
 * 기계: 시리즈(리듬 시리즈, parent 없음) > 테스트 리듬 1 / 격투 시리즈(parent 없음) > 테스트 격투 1
 * 가게 A: 서울/테스트구, 영업 중, 좌표 있음, 테스트 리듬 1 (3대)
 * 가게 B: 서울/샘플구,   영업 중, 좌표 있음, 테스트 격투 1 (1대)
 * 가게 C: 경기남부/테스트시, 영업 종료, 좌표 없음, 테스트 리듬 1
 * 가게 D: 서울/테스트구, 영업 중, 좌표 없음, 기계 없음, 카드 정보 없음
 * </pre>
 */
class TestFixtures {
    Machine rhythmSeries, fightSeries, rhythm1, fight1;
    Store a, b, c, d;

    static TestFixtures persist(EntityManager em) {
        TestFixtures f = new TestFixtures();
        f.rhythmSeries = machine(em, "테스트 리듬 시리즈", "리듬", "TEST RHYTHM SERIES", Category.RHYTHM, null);
        f.fightSeries = machine(em, "테스트 격투 시리즈", "격투", "TEST FIGHT SERIES", Category.FIGHT, null);
        f.rhythm1 = machine(em, "테스트 리듬 1", "리듬1", "TEST RHYTHM 1", Category.RHYTHM, f.rhythmSeries);
        f.fight1 = machine(em, "테스트 격투 1", "격투1", "TEST FIGHT 1", Category.FIGHT, f.fightSeries);

        f.a = store(em, "서울", "테스트구", "테스트 오락실 A", true, "37.5000", "127.0000", new NetworkType(true, false, false, true, false));
        f.b = store(em, "서울", "샘플구", "테스트 오락실 B", true, "37.5100", "127.0100", new NetworkType(false, true, false, false, false));
        f.c = store(em, "경기남부", "테스트시", "테스트 오락실 C", false, null, null, new NetworkType(true, true, true, true, true));
        f.d = store(em, "서울", "테스트구", "테스트 오락실 D", true, null, null, null);

        link(em, f.a, f.rhythm1, 3);
        link(em, f.b, f.fight1, 1);
        link(em, f.c, f.rhythm1, 2);
        em.flush();
        em.clear();
        return f;
    }

    private static Machine machine(EntityManager em, String ko, String shortName, String en, Category category, Machine parent) {
        Machine m = new Machine(null, ko, shortName, en, category, null, null, new ArrayList<>(), parent, new java.util.HashSet<>());
        em.persist(m);
        return m;
    }

    private static Store store(EntityManager em, String city1, String city2, String name, boolean isop,
                               String lat, String lng, NetworkType network) {
        Store s = new Store(null, city1, city2, name, "테스트 주소", null, isop, lat, lng, null, null, null, null, network, new ArrayList<>());
        em.persist(s);
        return s;
    }

    private static void link(EntityManager em, Store store, Machine machine, int count) {
        em.persist(new StoreMachine(null, machine, store, count, null));
    }
}
