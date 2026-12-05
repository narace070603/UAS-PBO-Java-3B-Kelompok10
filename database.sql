-- Jalankan di MySQL (phpMyAdmin / MySQL Workbench / XAMPP)
CREATE DATABASE IF NOT EXISTS db_warnet;
USE db_warnet;

CREATE TABLE operator (
    id       INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(30) NOT NULL UNIQUE,
    password CHAR(64)    NOT NULL,          -- hash SHA-256
    nama     VARCHAR(50) NOT NULL
);

CREATE TABLE komputer (
    id_pc   INT AUTO_INCREMENT PRIMARY KEY,
    nama_pc VARCHAR(20) NOT NULL UNIQUE,
    status  ENUM('TERSEDIA','DIPAKAI','RUSAK') NOT NULL DEFAULT 'TERSEDIA',
    jenis   ENUM('REGULER','VIP','MEETING')    NOT NULL DEFAULT 'REGULER'
);

CREATE TABLE member (
    id_member  INT AUTO_INCREMENT PRIMARY KEY,
    nama       VARCHAR(50) NOT NULL,
    no_hp      VARCHAR(15) NOT NULL UNIQUE,
    jenis      ENUM('REGULER','VIP','MEETING') NOT NULL DEFAULT 'REGULER',  -- (lama) member sekarang 1 jenis, tidak dipakai lagi
    saldo      INT         NOT NULL DEFAULT 0,   -- saldo member dalam RUPIAH
    sisa_menit INT         NOT NULL DEFAULT 0,   -- (lama) saldo dalam menit, tidak dipakai lagi
    tgl_daftar DATETIME    NOT NULL
);

CREATE TABLE topup (
    id_topup  INT AUTO_INCREMENT PRIMARY KEY,
    id_member INT      NOT NULL,
    menit     INT      NOT NULL,                 -- (lama) tidak dipakai lagi, diisi 0
    harga     INT      NOT NULL,                 -- nominal top-up = saldo yang masuk (Rp)
    waktu     DATETIME NOT NULL,
    metode_bayar VARCHAR(10) NOT NULL DEFAULT 'TUNAI',   -- TUNAI / QRIS
    FOREIGN KEY (id_member) REFERENCES member(id_member)
);

CREATE TABLE sesi (
    id_sesi        INT AUTO_INCREMENT PRIMARY KEY,
    id_pc          INT         NOT NULL,
    pelanggan      VARCHAR(50) NOT NULL,
    id_member      INT         NULL,          -- NULL = non-member
    waktu_mulai    DATETIME    NOT NULL,
    target_menit   INT         NULL,          -- billing non-member (menit), NULL = waktu bebas
    waktu_selesai  DATETIME    NULL,
    durasi_menit   INT         NULL,
    total_biaya    INT         NULL,          -- dibayar tunai
    biaya_normal   INT         NULL,          -- biaya sebelum potongan saldo
    saldo_terpakai INT         NULL,          -- (lama) menit saldo yang dipotong
    sisa_saldo     INT         NULL,          -- (lama) sisa saldo menit setelah sesi
    potong_saldo   INT         NULL,          -- saldo member (Rp) yang dipakai membayar sesi
    sisa_saldo_rp  INT         NULL,          -- sisa saldo member (Rp) setelah sesi
    metode_bayar   VARCHAR(10) NULL,          -- TUNAI / QRIS / SALDO (member), NULL = belum dibayar
    operator       VARCHAR(50) NULL,
    FOREIGN KEY (id_pc) REFERENCES komputer(id_pc),
    FOREIGN KEY (id_member) REFERENCES member(id_member)
);

-- Database lama (sebelum fitur member 3 jenis & billing) TIDAK perlu diubah manual:
-- aplikasi otomatis menambah kolom member.jenis, member.saldo, sesi.target_menit, sesi.potong_saldo,
-- sesi.sisa_saldo_rp, sesi.metode_bayar, dan topup.metode_bayar saat dibuka (database/Migrasi.java).
-- Saldo menit lama dikonversi ke rupiah.

-- Login awal: admin / admin123
INSERT INTO operator (username, password, nama)
VALUES ('admin', SHA2('admin123', 256), 'Operator Utama');

INSERT INTO komputer (nama_pc, jenis) VALUES
    ('PC-01','REGULER'),('PC-02','REGULER'),('PC-03','REGULER'),
    ('VIP-01','VIP'),('VIP-02','VIP'),
    ('MEET-A','MEETING'),('MEET-B','MEETING');
