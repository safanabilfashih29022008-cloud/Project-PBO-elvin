package com.kasir.database;

import com.kasir.model.Barang;
import com.kasir.model.LaporanHarian;
import com.kasir.model.Transaksi;

import javax.swing.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DatabaseHelper - Mengelola semua koneksi dan operasi ke database MySQL XAMPP.
 * Menggunakan pola Singleton agar hanya ada 1 koneksi aktif.
 */
public class DatabaseHelper {

    // ===================== KONFIGURASI KONEKSI =====================

    private static final String HOST     = "localhost";
    private static final String PORT     = "3306";
    private static final String DATABASE = "db_kasir";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "";   // default XAMPP kosong

    private static final String URL =
            "jdbc:mysql://" + HOST + ":" + PORT + "/" + DATABASE
            + "?useSSL=false&serverTimezone=Asia/Jakarta&allowPublicKeyRetrieval=true";

    // ===================== SINGLETON =====================

    private static DatabaseHelper instance;
    private Connection connection;

    private DatabaseHelper() {}

    public static DatabaseHelper getInstance() {
        if (instance == null) {
            instance = new DatabaseHelper();
        }
        return instance;
    }

    // ===================== KONEKSI =====================

    /**
     * Buka koneksi ke MySQL XAMPP.
     * @return true jika berhasil terhubung
     */
    public boolean connect() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(URL, USERNAME, PASSWORD);
            System.out.println("✅ Koneksi database berhasil!");
            return true;
        } catch (ClassNotFoundException e) {
            showError("Driver MySQL tidak ditemukan.\nPastikan mysql-connector-java ada di pom.xml.");
            return false;
        } catch (SQLException e) {
            showError("Gagal konek ke database!\n\n"
                    + "Pastikan:\n"
                    + "• XAMPP sudah dijalankan (Apache + MySQL)\n"
                    + "• Database 'db_kasir' sudah dibuat\n"
                    + "• Port MySQL: " + PORT + "\n\n"
                    + "Error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Tutup koneksi database.
     */
    public void disconnect() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                System.out.println("🔌 Koneksi database ditutup.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Cek apakah koneksi aktif, jika tidak coba reconnect.
     */
    public boolean isConnected() {
        try {
            return connection != null && !connection.isClosed() && connection.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    public Connection getConnection() {
        return connection;
    }

    // ===================== CRUD BARANG =====================

    /**
     * Ambil semua barang dari database.
     */
    public List<Barang> getAllBarang() {
        List<Barang> list = new ArrayList<>();
        String sql = "SELECT kode_barang, nama_barang, harga, stok FROM barang ORDER BY kode_barang";

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(new Barang(
                        rs.getString("kode_barang"),
                        rs.getString("nama_barang"),
                        rs.getDouble("harga"),
                        rs.getInt("stok")
                ));
            }
        } catch (SQLException e) {
            showError("Gagal mengambil data barang: " + e.getMessage());
        }
        return list;
    }

    /**
     * Tambah barang baru ke database.
     */
    public boolean insertBarang(Barang barang) {
        String sql = "INSERT INTO barang (kode_barang, nama_barang, harga, stok) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, barang.getKodeBarang());
            ps.setString(2, barang.getNamaBarang());
            ps.setDouble(3, barang.getHarga());
            ps.setInt(4, barang.getStok());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) { // Duplicate entry
                showError("Kode barang '" + barang.getKodeBarang() + "' sudah ada!");
            } else {
                showError("Gagal menambah barang: " + e.getMessage());
            }
            return false;
        }
    }

    /**
     * Update data barang (nama, harga, stok).
     */
    public boolean updateBarang(Barang barang) {
        String sql = "UPDATE barang SET nama_barang=?, harga=?, stok=? WHERE kode_barang=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, barang.getNamaBarang());
            ps.setDouble(2, barang.getHarga());
            ps.setInt(3, barang.getStok());
            ps.setString(4, barang.getKodeBarang());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            showError("Gagal update barang: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update stok barang saja (dipanggil saat transaksi).
     */
    public boolean updateStokBarang(String kodeBarang, int stokBaru) {
        String sql = "UPDATE barang SET stok=? WHERE kode_barang=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, stokBaru);
            ps.setString(2, kodeBarang);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            showError("Gagal update stok: " + e.getMessage());
            return false;
        }
    }

    /**
     * Hapus barang dari database.
     */
    public boolean deleteBarang(String kodeBarang) {
        String sql = "DELETE FROM barang WHERE kode_barang=?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, kodeBarang);
            int affected = ps.executeUpdate();
            return affected > 0;
        } catch (SQLException e) {
            if (e.getErrorCode() == 1451) { // Foreign key constraint
                showError("Barang tidak bisa dihapus karena sudah pernah ada di transaksi!");
            } else {
                showError("Gagal hapus barang: " + e.getMessage());
            }
            return false;
        }
    }

    // ===================== CRUD TRANSAKSI =====================

    /**
     * Simpan transaksi yang sudah selesai ke database (header + detail).
     * Menggunakan transaksi database (commit/rollback).
     */
    public boolean simpanTransaksi(Transaksi transaksi) {
        if (!transaksi.isSudahSelesai()) return false;

        String sqlHeader = "INSERT INTO transaksi "
                + "(id_transaksi, waktu_transaksi, total_bayar, uang_diterima, kembalian, status) "
                + "VALUES (?, ?, ?, ?, ?, 'SELESAI')";

        String sqlDetail = "INSERT INTO detail_transaksi "
                + "(id_transaksi, kode_barang, nama_barang, harga_satuan, jumlah, subtotal) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try {
            connection.setAutoCommit(false); // Mulai transaksi DB

            // Insert header transaksi
            try (PreparedStatement psHeader = connection.prepareStatement(sqlHeader)) {
                psHeader.setString(1, transaksi.getIdTransaksi());
                psHeader.setTimestamp(2, Timestamp.valueOf(transaksi.getWaktuTransaksi()));
                psHeader.setDouble(3, transaksi.getTotalBayar());
                psHeader.setDouble(4, transaksi.getUangDiterima());
                psHeader.setDouble(5, transaksi.getKembalian());
                psHeader.executeUpdate();
            }

            // Insert semua detail item
            try (PreparedStatement psDetail = connection.prepareStatement(sqlDetail)) {
                for (Transaksi.ItemTransaksi item : transaksi.getDaftarItem()) {
                    psDetail.setString(1, transaksi.getIdTransaksi());
                    psDetail.setString(2, item.getBarang().getKodeBarang());
                    psDetail.setString(3, item.getBarang().getNamaBarang());
                    psDetail.setDouble(4, item.getBarang().getHarga());
                    psDetail.setInt(5, item.getJumlah());
                    psDetail.setDouble(6, item.getSubtotal());
                    psDetail.addBatch();

                    // Update stok di database
                    updateStokBarang(item.getBarang().getKodeBarang(), item.getBarang().getStok());
                }
                psDetail.executeBatch();
            }

            connection.commit(); // Commit semua jika sukses
            connection.setAutoCommit(true);
            return true;

        } catch (SQLException e) {
            try { connection.rollback(); connection.setAutoCommit(true); }
            catch (SQLException ex) { ex.printStackTrace(); }
            showError("Gagal menyimpan transaksi ke database!\n" + e.getMessage());
            return false;
        }
    }

    /**
     * Ambil semua transaksi dari tanggal tertentu (untuk laporan harian).
     */
    public LaporanHarian getLaporanHarian(LocalDate tanggal) {
        LaporanHarian laporan = new LaporanHarian(tanggal);

        String sqlTransaksi = "SELECT id_transaksi, waktu_transaksi, total_bayar, "
                + "uang_diterima, kembalian FROM transaksi "
                + "WHERE DATE(waktu_transaksi) = ? AND status = 'SELESAI' "
                + "ORDER BY waktu_transaksi";

        String sqlDetail = "SELECT kode_barang, nama_barang, harga_satuan, jumlah, subtotal "
                + "FROM detail_transaksi WHERE id_transaksi = ?";

        try (PreparedStatement psT = connection.prepareStatement(sqlTransaksi)) {
            psT.setDate(1, Date.valueOf(tanggal));
            ResultSet rsT = psT.executeQuery();

            while (rsT.next()) {
                // Buat objek Transaksi dari database
                Transaksi t = new Transaksi(
                        rsT.getString("id_transaksi"),
                        rsT.getTimestamp("waktu_transaksi").toLocalDateTime(),
                        rsT.getDouble("total_bayar"),
                        rsT.getDouble("uang_diterima"),
                        rsT.getDouble("kembalian")
                );

                // Ambil detail item transaksi
                try (PreparedStatement psD = connection.prepareStatement(sqlDetail)) {
                    psD.setString(1, t.getIdTransaksi());
                    ResultSet rsD = psD.executeQuery();
                    while (rsD.next()) {
                        Barang b = new Barang(
                                rsD.getString("kode_barang"),
                                rsD.getString("nama_barang"),
                                rsD.getDouble("harga_satuan"),
                                0 // stok tidak relevan di laporan
                        );
                        t.tambahItemDariDB(b, rsD.getInt("jumlah"), rsD.getDouble("subtotal"));
                    }
                }

                laporan.tambahTransaksiDariDB(t);
            }
        } catch (SQLException e) {
            showError("Gagal mengambil laporan harian: " + e.getMessage());
        }

        return laporan;
    }

    /**
     * Generate ID transaksi berikutnya secara otomatis berdasarkan ID urutan terakhir di DB.
     * Format output: TRX-0001, TRX-0002, dst.
     */
    public String generateIdTransaksi() {
        String sql = "SELECT id_transaksi FROM transaksi ORDER BY id_transaksi DESC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                String idTerakhir = rs.getString("id_transaksi");
                if (idTerakhir != null && idTerakhir.startsWith("TRX-") && idTerakhir.length() > 4) {
                    try {
                        int angka = Integer.parseInt(idTerakhir.substring(4)); // Ambil angka setelah "TRX-"
                        angka++; // Naikkan 1 angka
                        return String.format("TRX-%04d", angka);
                    } catch (NumberFormatException e) {
                        System.err.println("⚠️ Format id_transaksi terakhir tidak standar: " + idTerakhir);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "TRX-0001"; // Default jika tabel transaksi masih kosong
    }

    /**
     * Generate Kode Barang berikutnya secara otomatis dengan mendeteksi kode terakhir di DB.
     * Format output: BRG001, BRG002, dst.
     */
    public String generateKodeBarang() {
        String kodeBaru = "BRG001"; // Default jika tabel barang masih kosong
        String sql = "SELECT kode_barang FROM barang ORDER BY kode_barang DESC LIMIT 1";

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                String kodeTerakhir = rs.getString("kode_barang");
                
                // Memastikan kode terakhir menggunakan format "BRGxxx" sebelum di-parse
                if (kodeTerakhir != null && kodeTerakhir.startsWith("BRG") && kodeTerakhir.length() > 3) {
                    try {
                        int angka = Integer.parseInt(kodeTerakhir.substring(3)); // Ambil angka setelah "BRG"
                        angka++; // Naikkan 1 angka
                        kodeBaru = String.format("BRG%03d", angka); // Gabungkan kembali menjadi format 3 digit
                    } catch (NumberFormatException e) {
                        System.err.println("⚠️ Format kode_barang terakhir tidak standar angka: " + kodeTerakhir);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return kodeBaru;
    }

    // ===================== HELPER =====================

    private void showError(String pesan) {
        System.err.println("❌ DB Error: " + pesan);
        SwingUtilities.invokeLater(() ->
                JOptionPane.showMessageDialog(null, pesan, "Database Error", JOptionPane.ERROR_MESSAGE));
    }
}