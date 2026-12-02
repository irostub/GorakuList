package me.nirobase.goraku.web;

import java.util.List;

/** 검색 필터의 지역 목록(goraku-client constants/location.ts 그대로, "전체"는 빈 값으로 처리). */
public final class Locations {
    public static final String SEOUL = "서울";
    public static final String GYEONGGI = "경기남부";

    public static final List<String> SEOUL_GU = List.of(
            "강남구", "강동구", "강북구", "강서구", "관악구", "광진구", "구로구", "금천구", "노원구",
            "도봉구", "동대문구", "동작구", "마포구", "서대문구", "서초구", "성동구", "성북구", "송파구",
            "양천구", "영등포구", "용산구", "은평구", "종로구", "중구", "중랑구");

    public static final List<String> GYEONGGI_GU = List.of(
            "과천시", "광명시", "광주시", "군포시", "부천시", "성남시", "수원시", "시흥시", "안산시", "안성시",
            "안양시", "양평군", "여주시", "오산시", "용인시", "의왕시", "이천시", "평택시", "하남시", "화성시");

    private Locations() {
    }
}
