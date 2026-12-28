ALTER TABLE kindergartens
    ADD COLUMN shown_on_map BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN sido_code CHAR(2) NOT NULL DEFAULT '00',
    ADD COLUMN sigungu_code CHAR(5) NOT NULL DEFAULT '00000',
    ADD COLUMN sigungu VARCHAR(100) NULL,
    ADD COLUMN legal_dong VARCHAR(50) NULL,
    ADD COLUMN admin_dong VARCHAR(50) NULL,
    ADD COLUMN name_normalized VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '',
    ADD COLUMN name_chosung VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL DEFAULT '';

CREATE INDEX idx_kindergartens_map_area ON kindergartens (shown_on_map, lat, lng);
