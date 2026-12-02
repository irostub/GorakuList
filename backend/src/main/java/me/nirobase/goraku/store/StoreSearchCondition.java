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
    private Double latitude;
    private Double longitude;
    private String integrationSearch;
}
