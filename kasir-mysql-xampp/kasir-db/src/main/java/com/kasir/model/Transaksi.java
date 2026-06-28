package com.kasir.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Class Transaksi - merepresentasikan satu transaksi penjualan.
 * Mendukung pembuatan baru (dari UI) maupun load dari database.
 */
public class Transaksi {

    // ===================== INNER CLASS =====================

    public static class ItemTransaksi {
        private Barang barang;
        private int jumlah;
        private double subtotal;

        public ItemTransaksi(Barang barang, int jumlah) {
            this.barang = barang;
            this.jumlah = jumlah;
            this.subtotal = barang.getHarga() * jumlah;
        }

        // Constructor khusus load dari DB (subtotal bisa berbeda karena snapshot harga)
        public ItemTransaksi(Barang barang, int jumlah, double subtotalDariDB) {
            this.barang = barang;
            this.jumlah = jumlah;
            this.subtotal = subtotalDariDB;
        }

        public Barang getBarang() { return barang; }
        public int getJumlah() { return jumlah; }
        public double getSubtotal() { return subtotal; }

        public String getSubtotalFormatted() {
            return String.format("Rp %,.0f", subtotal);
        }

        @Override
        public String toString() {
            return String.format("%-20s x%-3d = %s",
                    barang.getNamaBarang(), jumlah, getSubtotalFormatted());
        }
    }

    // ===================== ATRIBUT =====================

    private static int counterID = 1;

    private String idTransaksi;
    private LocalDateTime waktuTransaksi;
    private List<ItemTransaksi> daftarItem;
    private double totalBayar;
    private double uangDiterima;
    private double kembalian;
    private boolean sudahSelesai;

    // ===================== CONSTRUCTOR =====================

    /** Constructor untuk transaksi BARU dari UI. ID di-generate otomatis. */
    public Transaksi() {
        this.idTransaksi = String.format("TRX-%04d", counterID++);
        this.waktuTransaksi = LocalDateTime.now();
        this.daftarItem = new ArrayList<>();
        this.totalBayar = 0;
        this.sudahSelesai = false;
    }

    /** Constructor untuk transaksi BARU dengan ID dari database. */
    public Transaksi(String idDariDB) {
        this.idTransaksi = idDariDB;
        this.waktuTransaksi = LocalDateTime.now();
        this.daftarItem = new ArrayList<>();
        this.totalBayar = 0;
        this.sudahSelesai = false;
    }

    /** Constructor untuk LOAD transaksi dari database (sudah selesai). */
    public Transaksi(String idTransaksi, LocalDateTime waktu,
                     double totalBayar, double uangDiterima, double kembalian) {
        this.idTransaksi = idTransaksi;
        this.waktuTransaksi = waktu;
        this.daftarItem = new ArrayList<>();
        this.totalBayar = totalBayar;
        this.uangDiterima = uangDiterima;
        this.kembalian = kembalian;
        this.sudahSelesai = true;
    }

    // ===================== METHOD UTAMA =====================

    /**
     * Tambahkan barang ke dalam transaksi baru (dari UI).
     */
    public boolean tambahItem(Barang barang, int jumlah) {
        if (sudahSelesai || jumlah <= 0) return false;

        // Cek duplikat di keranjang
        for (ItemTransaksi item : daftarItem) {
            if (item.getBarang().getKodeBarang().equals(barang.getKodeBarang())) {
                if (barang.getStok() < jumlah) return false;
                daftarItem.remove(item);
                break;
            }
        }

        if (!barang.kurangiStok(jumlah)) return false;

        daftarItem.add(new ItemTransaksi(barang, jumlah));
        hitungTotal();
        return true;
    }

    /**
     * Tambah item dari database (sudah ada subtotal-nya).
     * Dipanggil oleh DatabaseHelper saat load laporan.
     */
    public void tambahItemDariDB(Barang barang, int jumlah, double subtotal) {
        daftarItem.add(new ItemTransaksi(barang, jumlah, subtotal));
    }

    /**
     * Hitung ulang total dari semua item.
     */
    private void hitungTotal() {
        totalBayar = 0;
        for (ItemTransaksi item : daftarItem) {
            totalBayar += item.getSubtotal();
        }
    }

    /**
     * Proses pembayaran dari kasir.
     */
    public boolean prosesPembayaran(double uangDiterima) {
        if (daftarItem.isEmpty() || uangDiterima < totalBayar) return false;

        this.uangDiterima = uangDiterima;
        this.kembalian = uangDiterima - totalBayar;
        this.sudahSelesai = true;
        return true;
    }

    /**
     * Cetak struk ke String.
     */
    public String cetakStruk() {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

        sb.append("========================================\n");
        sb.append("         TOKO SERBA ADA - KASIR         \n");
        sb.append("========================================\n");
        sb.append("ID Transaksi : ").append(idTransaksi).append("\n");
        sb.append("Waktu        : ").append(waktuTransaksi.format(fmt)).append("\n");
        sb.append("----------------------------------------\n");
        sb.append(String.format("%-20s %4s %10s%n", "BARANG", "QTY", "SUBTOTAL"));
        sb.append("----------------------------------------\n");

        for (ItemTransaksi item : daftarItem) {
            sb.append(String.format("%-20s %4d %10s%n",
                    item.getBarang().getNamaBarang(),
                    item.getJumlah(),
                    item.getSubtotalFormatted()));
        }

        sb.append("----------------------------------------\n");
        sb.append(String.format("%-25s %s%n", "TOTAL         :", String.format("Rp %,.0f", totalBayar)));
        sb.append(String.format("%-25s %s%n", "UANG DITERIMA :", String.format("Rp %,.0f", uangDiterima)));
        sb.append(String.format("%-25s %s%n", "KEMBALIAN     :", String.format("Rp %,.0f", kembalian)));
        sb.append("========================================\n");
        sb.append("      Terima kasih sudah berbelanja!    \n");
        sb.append("========================================\n");

        return sb.toString();
    }

    // ===================== GETTER =====================

    public String getIdTransaksi() { return idTransaksi; }
    public LocalDateTime getWaktuTransaksi() { return waktuTransaksi; }
    public List<ItemTransaksi> getDaftarItem() { return daftarItem; }
    public double getTotalBayar() { return totalBayar; }
    public double getUangDiterima() { return uangDiterima; }
    public double getKembalian() { return kembalian; }
    public boolean isSudahSelesai() { return sudahSelesai; }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        return String.format("%s | %s | %d item | Rp %,.0f",
                idTransaksi, waktuTransaksi.format(fmt), daftarItem.size(), totalBayar);
    }
}
