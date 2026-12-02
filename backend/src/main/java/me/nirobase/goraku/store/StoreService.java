package me.nirobase.goraku.store;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {
    private final StoreRepository storeRepository;
    private final StoreSearchRepository storeSearchRepository;

    @Cacheable(value = "integrationStrList", unless = "#result == null")
    public Page<StoreDto> integrationSearchStore(StoreSearchCondition c) {
        return storeSearchRepository.findByKeyword(
                        PageRequest.of(c.getPage(), c.getLimit()),
                        c.getIntegrationSearch(),
                        c.getCity1(), c.getCity2(),
                        c.getCardK(), c.getCardN(), c.getCardS(), c.getCardT(), c.getCardA(),
                        c.getIsOp(), c.getMachineId(), c.getLatitude(), c.getLongitude())
                .map(s -> new StoreDto(s, false));
    }

    public StoreDto getStoreDetail(Long id) {
        Store store = storeRepository.findAllRelationById(id)
                .orElseThrow(StoreNotFoundException::new);
        sortStoreMachine(store);
        return new StoreDto(store, true);
    }

    /** 랜덤 추천 가게. 2단계 홈은 지금 클라이언트 구성을 유지해 쓰지 않는다(새 문구가 필요해 보류). JSON API로도 노출하지 않는다. */
    public StoreDto getStoreRandom() {
        Store store = storeSearchRepository.findRandom()
                .orElseThrow(StoreNotFoundException::new);
        sortStoreMachine(store);
        return new StoreDto(store, true);
    }

    /** sitemap.xml 용. */
    public List<Long> getAllStoreIds() {
        return storeRepository.findAllIds();
    }

    /** 가게가 있는 (시/도, 구/군) 조합(정렬됨). */
    public List<String[]> getRegions() {
        return storeRepository.findAllRegions().stream()
                .map(r -> new String[]{(String) r[0], (String) r[1]})
                .toList();
    }

    /** city2 가 null 이면 시/도만 확인한다. */
    public boolean regionExists(String city1, String city2) {
        return getRegions().stream().anyMatch(r -> r[0].equals(city1) && (city2 == null || r[1].equals(city2)));
    }

    private void sortStoreMachine(Store store) {
        store.getMachines().sort(Comparator.comparing(sm -> sm.getMachine().getCategory()));
    }
}
