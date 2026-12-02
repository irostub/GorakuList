package me.nirobase.goraku.machine;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

@RequiredArgsConstructor
@Service
public class MachineService {
    private final MachineRepository machineRepository;

    public List<MachineDto> getMachineParent() {
        return machineRepository.findAllByParentIsNull().stream()
                .map(MachineDto::new)
                .toList();
    }

    public List<String> searchMachineByName(String machineName, Integer limit) {
        return machineRepository.findAllByMachineName(machineName).stream()
                .map(Machine::getKoName)
                .limit(limit)
                .toList();
    }

    public Optional<Machine> findById(Long id) {
        return machineRepository.findById(id);
    }

    /** sitemap 용: 가게가 하나 이상 있는 기계(하위 기계가 설치된 시리즈 포함) id, 오름차순. */
    public List<Long> getMachineIdsWithStores() {
        Set<Long> ids = new TreeSet<>(machineRepository.findIdsWithStores());
        ids.addAll(machineRepository.findParentIdsWithStores());
        return List.copyOf(ids);
    }
}
