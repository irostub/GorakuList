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
}
