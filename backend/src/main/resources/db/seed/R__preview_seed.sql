-- preview 프로필 전용 시드(가짜 데이터). 반복 마이그레이션이라 모든 V 마이그레이션 뒤에 실행된다.
-- 실제 가게·기계 정보를 쓰지 않는다. H2에서만 돈다(마지막 줄의 RESTART는 H2 문법).

INSERT INTO machine (id, ko_name, short_name, en_name, category, parent_id) VALUES (1, '테스트 리듬 시리즈', '리듬', 'Test Rhythm Series', 'RHYTHM', NULL);
INSERT INTO machine (id, ko_name, short_name, en_name, category, parent_id) VALUES (2, '테스트 격투 시리즈', '격투', 'Test Fight Series', 'FIGHT', NULL);
INSERT INTO machine (id, ko_name, short_name, en_name, category, parent_id) VALUES (3, '테스트 레이싱 시리즈', '레이싱', 'Test Racing Series', 'RACING', NULL);
INSERT INTO machine (id, ko_name, short_name, en_name, category, parent_id) VALUES (4, '테스트 리듬 1', '리듬1', 'Test Rhythm 1', 'RHYTHM', 1);
INSERT INTO machine (id, ko_name, short_name, en_name, category, parent_id) VALUES (5, '테스트 리듬 2', '리듬2', 'Test Rhythm 2', 'RHYTHM', 1);
INSERT INTO machine (id, ko_name, short_name, en_name, category, parent_id) VALUES (6, '테스트 격투 1', '격투1', 'Test Fight 1', 'FIGHT', 2);
INSERT INTO machine (id, ko_name, short_name, en_name, category, parent_id) VALUES (7, '테스트 격투 2', '격투2', 'Test Fight 2', 'FIGHT', 2);
INSERT INTO machine (id, ko_name, short_name, en_name, category, parent_id) VALUES (8, '테스트 레이싱 1', '레이싱1', 'Test Racing 1', 'RACING', 3);

INSERT INTO store (id, city1, city2, name, address, uptime, isop, latitude, longitude, contact, twitter, website, thumbnail, k, n, s, t, a) VALUES (1, '서울', '테스트구', '테스트 오락실 1', '서울 테스트구 테스트로 1', '10:00 ~ 22:00', TRUE, '37.5037', '127.1053', '000-0000-0001', NULL, NULL, NULL, FALSE, TRUE, FALSE, TRUE, FALSE);
INSERT INTO store (id, city1, city2, name, address, uptime, isop, latitude, longitude, contact, twitter, website, thumbnail, k, n, s, t, a) VALUES (2, '서울', '샘플구', '테스트 오락실 2', '서울 샘플구 테스트로 2', '10:00 ~ 22:00', TRUE, '37.5074', '127.1106', '000-0000-0002', NULL, NULL, NULL, TRUE, FALSE, TRUE, FALSE, TRUE);
INSERT INTO store (id, city1, city2, name, address, uptime, isop, latitude, longitude, contact, twitter, website, thumbnail, k, n, s, t, a) VALUES (3, '경기남부', '테스트시', '테스트 오락실 3', '경기남부 테스트시 테스트로 3', '10:00 ~ 22:00', TRUE, '37.5111', '127.1159', '000-0000-0003', NULL, NULL, NULL, FALSE, TRUE, FALSE, TRUE, FALSE);
INSERT INTO store (id, city1, city2, name, address, uptime, isop, latitude, longitude, contact, twitter, website, thumbnail, k, n, s, t, a) VALUES (4, '경기남부', '샘플시', '테스트 오락실 4', '경기남부 샘플시 테스트로 4', '10:00 ~ 22:00', TRUE, '37.5148', '127.1212', '000-0000-0004', NULL, NULL, NULL, TRUE, FALSE, TRUE, FALSE, TRUE);
INSERT INTO store (id, city1, city2, name, address, uptime, isop, latitude, longitude, contact, twitter, website, thumbnail, k, n, s, t, a) VALUES (5, '서울', '테스트구', '테스트 오락실 5', '서울 테스트구 테스트로 5', '10:00 ~ 22:00', TRUE, '37.5185', '127.1265', '000-0000-0005', NULL, NULL, NULL, FALSE, TRUE, FALSE, TRUE, FALSE);
INSERT INTO store (id, city1, city2, name, address, uptime, isop, latitude, longitude, contact, twitter, website, thumbnail, k, n, s, t, a) VALUES (6, '서울', '샘플구', '테스트 오락실 6', '서울 샘플구 테스트로 6', '10:00 ~ 22:00', TRUE, '37.5222', '127.1318', '000-0000-0006', NULL, NULL, NULL, TRUE, FALSE, TRUE, FALSE, TRUE);
INSERT INTO store (id, city1, city2, name, address, uptime, isop, latitude, longitude, contact, twitter, website, thumbnail, k, n, s, t, a) VALUES (7, '경기남부', '테스트시', '테스트 오락실 7', '경기남부 테스트시 테스트로 7', '10:00 ~ 22:00', TRUE, '37.5259', '127.1371', '000-0000-0007', NULL, NULL, NULL, FALSE, TRUE, FALSE, TRUE, FALSE);
INSERT INTO store (id, city1, city2, name, address, uptime, isop, latitude, longitude, contact, twitter, website, thumbnail, k, n, s, t, a) VALUES (8, '경기남부', '샘플시', '테스트 오락실 8', '경기남부 샘플시 테스트로 8', '10:00 ~ 22:00', FALSE, '37.5296', '127.1424', '000-0000-0008', NULL, NULL, NULL, TRUE, FALSE, TRUE, FALSE, TRUE);

INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (1, 5, 1, 2, NULL);
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (2, 7, 1, 2, NULL);
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (3, 6, 2, 3, '테스트 설명');
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (4, 7, 3, 1, NULL);
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (5, 4, 3, 1, NULL);
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (6, 8, 4, 2, '테스트 설명');
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (7, 4, 5, 3, NULL);
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (8, 6, 5, 3, NULL);
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (9, 5, 6, 1, '테스트 설명');
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (10, 6, 7, 2, NULL);
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (11, 8, 7, 2, NULL);
INSERT INTO store_machine (id, machine_id, store_id, machine_count, description) VALUES (12, 7, 8, 3, '테스트 설명');

ALTER TABLE machine ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE store ALTER COLUMN id RESTART WITH 1000;
ALTER TABLE store_machine ALTER COLUMN id RESTART WITH 1000;
