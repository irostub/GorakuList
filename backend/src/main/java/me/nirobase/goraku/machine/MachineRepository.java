package me.nirobase.goraku.machine;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Transactional(readOnly = true)
public interface MachineRepository extends JpaRepository<Machine, Long> {
    List<Machine> findAllByParentIsNull();

    @Query("select m " +
            "from Machine m " +
            "where m.parent is not null and (" +
            "m.enName like %:machineName% or " +
            "m.koName like %:machineName% or " +
            "m.shortName like %:machineName%)")
    List<Machine> findAllByMachineName(String machineName);

    /** 가게에 직접 설치된 기계 id. */
    @Query("select distinct m.id from StoreMachine sm join sm.machine m where sm.store.isop = true")
    List<Long> findIdsWithStores();

    /** 가게에 설치된 기계의 상위 기계 id(시리즈 페이지용). */
    @Query("select distinct m.parent.id from StoreMachine sm join sm.machine m where m.parent is not null and sm.store.isop = true")
    List<Long> findParentIdsWithStores();
}
