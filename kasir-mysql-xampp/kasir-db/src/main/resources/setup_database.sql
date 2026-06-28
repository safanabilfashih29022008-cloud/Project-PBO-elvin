-- ============================================================
--  APLIKASI KASIR - SQL SETUP UNTUK XAMPP / phpMyAdmin
--  Jalankan script ini di phpMyAdmin sebelum menjalankan app
-- ============================================================

-- 1. Buat database
CREATE DATABASE IF NOT EXISTS db_kasir
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE db_kasir;

-- ============================================================
-- 2. Tabel BARANG
-- ============================================================
CREATE TABLE IF NOT EXISTS barang (
    kode_barang   VARCHAR(10)    NOT NULL PRIMARY KEY,
    nama_barang   VARCHAR(100)   NOT NULL,
    harga         DECIMAL(12, 2) NOT NULL DEFAULT 0,
    stok          INT            NOT NULL DEFAULT 0,
    created_at    TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ============================================================
-- 3. Tabel TRANSAKSI (header)
-- ============================================================
CREATE TABLE IF NOT EXISTS transaksi (
    id_transaksi    VARCHAR(20)    NOT NULL PRIMARY KEY,
    waktu_transaksi DATETIME       NOT NULL,
    total_bayar     DECIMAL(12, 2) NOT NULL DEFAULT 0,
    uang_diterima   DECIMAL(12, 2) NOT NULL DEFAULT 0,
    kembalian       DECIMAL(12, 2) NOT NULL DEFAULT 0,
    status          ENUM('PROSES', 'SELESAI') DEFAULT 'PROSES',
    created_at      TIMESTAMP      DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ============================================================
-- 4. Tabel DETAIL_TRANSAKSI (item per transaksi)
-- ============================================================
CREATE TABLE IF NOT EXISTS detail_transaksi (
    id              INT            NOT NULL AUTO_INCREMENT PRIMARY KEY,
    id_transaksi    VARCHAR(20)    NOT NULL,
    kode_barang     VARCHAR(10)    NOT NULL,
    nama_barang     VARCHAR(100)   NOT NULL,  -- snapshot nama saat transaksi
    harga_satuan    DECIMAL(12, 2) NOT NULL,  -- snapshot harga saat transaksi
    jumlah          INT            NOT NULL DEFAULT 1,
    subtotal        DECIMAL(12, 2) NOT NULL DEFAULT 0,
    FOREIGN KEY (id_transaksi) REFERENCES transaksi(id_transaksi) ON DELETE CASCADE,
    FOREIGN KEY (kode_barang)  REFERENCES barang(kode_barang)     ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ============================================================
-- 5. Data contoh barang
-- ============================================================
INSERT INTO barang (kode_barang, nama_barang, harga, stok) VALUES
('BRG001', 'Nasi Goreng',   15000, 50),
('BRG002', 'Mie Ayam',      12000, 40),
('BRG003', 'Es Teh Manis',   5000, 100),
('BRG004', 'Kopi Susu',      8000, 80),
('BRG005', 'Ayam Goreng',   20000, 30),
('BRG006', 'Soto Ayam',     18000, 25),
('BRG007', 'Jus Alpukat',   12000, 20),
('BRG008', 'Air Mineral',    3000, 200)
ON DUPLICATE KEY UPDATE nama_barang = VALUES(nama_barang);

-- ============================================================
-- 6. View untuk laporan harian (opsional, bisa dipakai di phpMyAdmin)
-- ============================================================
CREATE OR REPLACE VIEW v_laporan_harian AS
SELECT
    DATE(t.waktu_transaksi)          AS tanggal,
    COUNT(DISTINCT t.id_transaksi)   AS jumlah_transaksi,
    SUM(t.total_bayar)               AS total_pendapatan,
    AVG(t.total_bayar)               AS rata_rata_transaksi
FROM transaksi t
WHERE t.status = 'SELESAI'
GROUP BY DATE(t.waktu_transaksi)
ORDER BY tanggal DESC;

CREATE OR REPLACE VIEW v_barang_terlaris AS
SELECT
    dt.kode_barang,
    dt.nama_barang,
    SUM(dt.jumlah)    AS total_terjual,
    SUM(dt.subtotal)  AS total_pendapatan
FROM detail_transaksi dt
JOIN transaksi t ON dt.id_transaksi = t.id_transaksi
WHERE t.status = 'SELESAI'
GROUP BY dt.kode_barang, dt.nama_barang
ORDER BY total_terjual DESC;

SELECT 'Database db_kasir berhasil dibuat!' AS info;
