-- V2: 정규화 검색 칼럼. 값은 앱이 채운다(V2_1 Java 마이그레이션, 이후 저장·수정 때 엔티티 콜백).
ALTER TABLE store ADD COLUMN search_text VARCHAR(2048);
ALTER TABLE store ADD COLUMN search_chosung VARCHAR(2048);
ALTER TABLE machine ADD COLUMN search_text VARCHAR(1024);
ALTER TABLE machine ADD COLUMN search_chosung VARCHAR(1024);
