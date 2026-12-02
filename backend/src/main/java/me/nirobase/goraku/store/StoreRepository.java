package me.nirobase.goraku.store;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Transactional(readOnly = true)
public interface StoreRepository extends JpaRepository<Store, Long> {
    @Query("select s from Store s where s.id=:id")
    @EntityGraph(attributePaths = {"machines", "machines.machine", "machines.machine.parent"})
    Optional<Store> findAllRelationById(@Param("id") Long id);

    /** sitemap.xml 용: 모든 가게 id. */
    @Query("select s.id from Store s order by s.id")
    List<Long> findAllIds();

    /** 지역 경로(/region)와 sitemap 용: 가게가 있는 영업 중인 가게가 있는 (시/도, 구/군) 조합(빈 구/군 제외). */
    @Query("select distinct s.city1, s.city2 from Store s where s.isop = true and s.city2 <> '' order by s.city1, s.city2")
    List<Object[]> findAllRegions();
}
