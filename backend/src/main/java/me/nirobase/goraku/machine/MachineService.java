package me.nirobase.goraku.machine;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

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
}
