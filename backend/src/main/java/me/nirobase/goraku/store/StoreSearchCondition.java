package me.nirobase.goraku.store;

import lombok.Data;

@Data
public class StoreSearchCondition {
    private String city1;
    private String city2;
    private Boolean cardK;
    private Boolean cardN;
    private Boolean cardS;
    private Boolean cardT;
    private Boolean cardA;
    private Boolean isOp = true;
    private Integer page = 0;
    private Integer limit = 30;
    static final int MAX_LIMIT = 100;
    private Double latitude;
    private Double longitude;
    private String integrationSearch;
    /** 기계 id(그 기계나 하위 기계가 있는 가게만). */
    private Long machineId;

    /** 1~100으로 보정한다(예전 화면은 60을 보낸다). */
    public void setLimit(Integer limit) {
        this.limit = limit == null ? 30 : Math.min(Math.max(limit, 1), MAX_LIMIT);
    }

    public void setPage(Integer page) {
        this.page = page == null ? 0 : Math.max(page, 0);
    }
}
