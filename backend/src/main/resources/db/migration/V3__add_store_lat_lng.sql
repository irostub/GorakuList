-- V3: 숫자 좌표. 값은 V3_1 Java 마이그레이션이 문자열 latitude/longitude 에서 채운다. 기존 문자열 칼럼은 그대로 둔다.
ALTER TABLE store ADD COLUMN lat DOUBLE PRECISION;
ALTER TABLE store ADD COLUMN lng DOUBLE PRECISION;
