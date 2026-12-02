package me.nirobase.goraku.machine;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import me.nirobase.goraku.search.SearchText;
import me.nirobase.goraku.store.StoreMachine;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
public class Machine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String koName;

    private String shortName;

    private String enName;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false)
    private Category category;

    private String company;

    private String description;

    @OneToMany(mappedBy = "machine", fetch = FetchType.LAZY)
    private List<StoreMachine> stores = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    private Machine parent;

    @OneToMany(mappedBy = "parent", fetch = FetchType.LAZY)
    private Set<Machine> childMachine = new HashSet<>();

    /** 검색용 정규화 텍스트(한글 이름+약칭+영문 이름). 저장·수정 때 채운다. */
    @JsonIgnore // 검색·정렬용 내부 칼럼. API 응답 형태를 바꾸지 않는다
    @Column(name = "search_text")
    private String searchText;

    @JsonIgnore // 검색·정렬용 내부 칼럼. API 응답 형태를 바꾸지 않는다
    @Column(name = "search_chosung")
    private String searchChosung;

    public Machine(Long id, String koName, String shortName, String enName, Category category, String company,
                   String description, List<StoreMachine> stores, Machine parent, Set<Machine> childMachine) {
        this.id = id;
        this.koName = koName;
        this.shortName = shortName;
        this.enName = enName;
        this.category = category;
        this.company = company;
        this.description = description;
        this.stores = stores;
        this.parent = parent;
        this.childMachine = childMachine;
    }

    @PrePersist
    @PreUpdate
    void syncSearchColumns() {
        this.searchText = SearchText.machine(koName, shortName, enName);
        this.searchChosung = SearchText.chosung(searchText);
    }

    public void updateChangeableData(String category, String company, String description, String enName, String koName, String shortName) {
        this.category = Category.valueOf(category.toUpperCase());
        this.company = company;
        this.description = description;
        this.enName = enName;
        this.koName = koName;
        this.shortName = shortName;
    }

    @Override
    public String toString() {
        return "Machine{" +
                "id=" + id +
                ", koName='" + koName + '\'' +
                ", shortName='" + shortName + '\'' +
                ", category=" + category +
                '}';
    }
}