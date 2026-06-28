package com.kasir.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Class LaporanHarian - merangkum semua transaksi dalam satu hari.
 * Mendukung penambahan transaksi dari UI maupun dari database.
 */
public class LaporanHarian {

    private LocalDate tanggalLaporan;
    private List<Transaksi> daftarTransaksi;

    // ===================== CONSTRUCTOR =====================

    public LaporanHarian() {
        this.tanggalLaporan = LocalDate.now();
        this.daftarTransaksi = new ArrayList<>();
    }

    public LaporanHarian(LocalDate tanggal) {
        this.tanggalLaporan = tanggal;
        this.daftarTransaksi = new ArrayList<>();
    }

    // ===================== METHOD =====================

    /**
     * Tambah transaksi dari UI (validasi tanggal + status selesai).
     */
    public boolean tambahTransaksi(Transaksi transaksi) {
        if (!transaksi.isSudahSelesai()) return false;

        LocalDate tglTransaksi = transaksi.getWaktuTransaksi().toLocalDate();
        if (!tglTransaksi.equals(tanggalLaporan)) return false;

        daftarTransaksi.add(transaksi);
        return true;
    }

    /**
     * Tambah transaksi langsung dari database (tidak perlu validasi, sudah difilter DB).
     * Dipanggil oleh DatabaseHelper.getLaporanHarian().
     */
    public void tambahTransaksiDariDB(Transaksi transaksi) {
        daftarTransaksi.add(transaksi);
    }

    /**
     * Total pendapatan hari ini.
     */
    public double getTotalPendapatan() {
        double total = 0;
        for (Transaksi t : daftarTransaksi) {
            total += t.getTotalBayar();
        }
        return total;
    }

    public int getJumlahTransaksi() {
        return daftarTransaksi.size();
    }

    public double getRataRataTransaksi() {
        if (daftarTransaksi.isEmpty()) return 0;
        return getTotalPendapatan() / getJumlahTransaksi();
    }

    public Transaksi getTransaksiTertinggi() {
        if (daftarTransaksi.isEmpty()) return null;
        Transaksi tertinggi = daftarTransaksi.get(0);
        for (Transaksi t : daftarTransaksi) {
            if (t.getTotalBayar() > tertinggi.getTotalBayar()) tertinggi = t;
        }
        return tertinggi;
    }

    /**
     * Barang terlaris berdasarkan jumlah yang terjual.
     */
    public Map<String, Integer> getBarangTerlaris() {
        Map<String, Integer> penjualan = new HashMap<>();
        for (Transaksi t : daftarTransaksi) {
            for (Transaksi.ItemTransaksi item : t.getDaftarItem()) {
                String nama = item.getBarang().getNamaBarang();
                penjualan.merge(nama, item.getJumlah(), Integer::sum);
            }
        }
        return penjualan;
    }

    /**
     * Cetak laporan harian ke String.
     */
    public String cetakLaporan() {
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter fmtTanggal = DateTimeFormatter.ofPattern("dd MMMM yyyy",
                new java.util.Locale("id", "ID"));

        sb.append("========================================\n");
        sb.append("         LAPORAN HARIAN KASIR           \n");
        sb.append("========================================\n");
        sb.append("Tanggal      : ").append(tanggalLaporan.format(fmtTanggal)).append("\n");
        sb.append("Sumber Data  : MySQL / XAMPP\n");
        sb.append("----------------------------------------\n");

        if (daftarTransaksi.isEmpty()) {
            sb.append("  Belum ada transaksi pada tanggal ini.\n");
        } else {
            sb.append("📊 RINGKASAN PENJUALAN\n");
            sb.append(String.format("  Jumlah Transaksi  : %d transaksi%n", getJumlahTransaksi()));
            sb.append(String.format("  Total Pendapatan  : Rp %,.0f%n", getTotalPendapatan()));
            sb.append(String.format("  Rata-rata / Trx   : Rp %,.0f%n", getRataRataTransaksi()));

            Transaksi tertinggi = getTransaksiTertinggi();
            if (tertinggi != null) {
                sb.append(String.format("  Transaksi Terbesar: %s (Rp %,.0f)%n",
                        tertinggi.getIdTransaksi(), tertinggi.getTotalBayar()));
            }

            sb.append("\n----------------------------------------\n");
            sb.append("🏆 BARANG TERLARIS\n");
            getBarangTerlaris().entrySet().stream()
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .forEach(e -> sb.append(String.format("  %-22s : %d pcs%n",
                            e.getKey(), e.getValue())));

            sb.append("\n----------------------------------------\n");
            sb.append("🧾 DAFTAR TRANSAKSI\n");
            for (Transaksi t : daftarTransaksi) {
                sb.append("  ").append(t.toString()).append("\n");
            }
        }

        sb.append("========================================\n");
        return sb.toString();
    }

    // ===================== GETTER =====================

    public LocalDate getTanggalLaporan() { return tanggalLaporan; }
    public List<Transaksi> getDaftarTransaksi() { return daftarTransaksi; }

    @Override
    public String toString() {
        return String.format("Laporan %s | %d Transaksi | Total: Rp %,.0f",
                tanggalLaporan, getJumlahTransaksi(), getTotalPendapatan());
    }
}
