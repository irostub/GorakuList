package me.nirobase.goraku.store;

import lombok.RequiredArgsConstructor;
import me.nirobase.goraku.common.PagingResponse;
import me.nirobase.goraku.common.Response;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/store")
public class StoreApiController {
    private final StoreService storeService;

    @GetMapping("/integration-search")
    public ResponseEntity<PagingResponse<List<StoreDto>>> integrationSearch(@ModelAttribute StoreSearchCondition condition) {
        Page<StoreDto> storeDtos = storeService.integrationSearchStore(condition);
        return ResponseEntity.ok(PagingResponse.success(storeDtos));
    }

    @GetMapping("/detail")
    public ResponseEntity<Response<StoreDto>> detail(@RequestParam Long storeId) {
        StoreDto storeDetail = storeService.getStoreDetail(storeId);
        return ResponseEntity.ok(Response.success(storeDetail));
    }
}
