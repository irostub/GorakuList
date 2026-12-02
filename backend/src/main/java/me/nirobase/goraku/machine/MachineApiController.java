package me.nirobase.goraku.machine;

import me.nirobase.goraku.common.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/machine")
public class MachineApiController {
    private final MachineService machineService;

    /**
     * @deprecated 현재 화면(goraku-client)이 호출하지 않는다. 3단계 "기계 필터"의 후보 목록(시리즈 단위)에 쓸 수 있어
     * 남겨 둔다. 3단계에서 쓰지 않기로 하면 삭제한다.
     */
    @Deprecated
    @GetMapping("/category")
    public ResponseEntity<Response<List<MachineDto>>> getGameType() {
        List<MachineDto> result = machineService.getMachineParent().stream()
                .sorted(Comparator.comparing(MachineDto::getShortName))
                .collect(Collectors.toList());
        return ResponseEntity.ok(Response.success(result));
    }

    @GetMapping("/search")
    public ResponseEntity<Response<List<String>>> searchMachine(@RequestParam(defaultValue = "") String machineName,
                                                                @RequestParam(required = false, defaultValue = "10") Integer limit) {
        machineName = machineName.toUpperCase();
        List<String> result = machineService.searchMachineByName(machineName, limit);
        return ResponseEntity.ok(Response.success(result));
    }
}
