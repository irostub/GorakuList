package me.nirobase.goraku.store;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import me.nirobase.goraku.search.Coordinates;
import me.nirobase.goraku.search.SearchText;
import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
public class Store {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String city1;

    @Column(nullable = false)
    private String city2;

    private String name;

    private String address;

    private String uptime;

    @Column(nullable = false)
    private Boolean isop;

    private String latitude;

    private String longitude;

    private String contact;

    private String twitter;

    private String website;

    private String thumbnail;

    @Embedded
    private NetworkType networkType;

    @OneToMany(mappedBy = "store", fetch = FetchType.LAZY)
    private List<StoreMachine> machines = new ArrayList<>();

    /** 검색용 정규화 텍스트(이름+주소+시/도+구/군). 저장·수정 때 채운다. */
    @JsonIgnore // 검색·정렬용 내부 칼럼. API 응답 형태를 바꾸지 않는다
    @Column(name = "search_text")
    private String searchText;

    @JsonIgnore // 검색·정렬용 내부 칼럼. API 응답 형태를 바꾸지 않는다
    @Column(name = "search_chosung")
    private String searchChosung;

    /** latitude/longitude 문자열을 숫자로 옮긴 값(한국 범위 밖이거나 숫자가 아니면 null). */
    @JsonIgnore // 검색·정렬용 내부 칼럼. API 응답 형태를 바꾸지 않는다
    private Double lat;

    @JsonIgnore // 검색·정렬용 내부 칼럼. API 응답 형태를 바꾸지 않는다
    private Double lng;

    public Store(Long id, String city1, String city2, String name, String address, String uptime, Boolean isop,
                 String latitude, String longitude, String contact, String twitter, String website, String thumbnail,
                 NetworkType networkType, List<StoreMachine> machines) {
        this.id = id;
        this.city1 = city1;
        this.city2 = city2;
        this.name = name;
        this.address = address;
        this.uptime = uptime;
        this.isop = isop;
        this.latitude = latitude;
        this.longitude = longitude;
        this.contact = contact;
        this.twitter = twitter;
        this.website = website;
        this.thumbnail = thumbnail;
        this.networkType = networkType;
        this.machines = machines;
    }

    @PrePersist
    @PreUpdate
    void syncDerivedColumns() {
        this.searchText = SearchText.store(name, address, city1, city2);
        this.searchChosung = SearchText.chosung(searchText);
        Double la = Coordinates.parseLat(latitude);
        Double ln = Coordinates.parseLng(longitude);
        if (la != null && ln != null) {
            this.lat = la;
            this.lng = ln;
        } else {
            this.lat = null;
            this.lng = null;
        }
    }

    public boolean isSetCoordinates() {
        if (latitude != null && longitude != null) {
            return true;
        }
        return false;
    }


    public void updateChangeableData(String city1, String city2, String name, String address, String uptime, Boolean isop, String latitude, String longitude, String contact, String twitter, String website, String thumbnail, Boolean k, Boolean n, Boolean s, Boolean t, Boolean a) {
        this.city1=city1;
        this.city2=city2;
        this.name=name;
        this.address=address;
        this.uptime=uptime;
        this. isop= isop;
        this.latitude=latitude;
        this.longitude=longitude;
        this.contact=contact;
        this.twitter=twitter;
        this.website=website;
        this.thumbnail=thumbnail;

        if (k != null || n != null || s != null || t != null || a != null) {
            this.networkType = new NetworkType(k, n, s, t, a);
        }
    }

    @Override
    public String toString() {
        return "Store{" +
                "id=" + id +
                ", city1='" + city1 + '\'' +
                ", city2='" + city2 + '\'' +
                ", name='" + name + '\'' +
                '}';
    }
}