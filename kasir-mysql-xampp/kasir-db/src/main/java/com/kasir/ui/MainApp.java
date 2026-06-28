package com.kasir.ui;

import com.kasir.database.DatabaseHelper;
import com.kasir.model.Barang;
import com.kasir.model.LaporanHarian;
import com.kasir.model.Transaksi;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * MainApp - GUI Kasir dengan koneksi MySQL XAMPP.
 * Fitur: Transaksi, Manajemen Barang (CRUD), Laporan Harian dari DB.
 */
public class MainApp extends JFrame {

    // ===================== DATABASE =====================
    private DatabaseHelper db = DatabaseHelper.getInstance();

    // ===================== DATA =====================
    private List<Barang> daftarBarang;
    private Transaksi transaksiAktif;
    private LaporanHarian laporanHarian = new LaporanHarian();

    // ===================== KOMPONEN UI =====================

    // Tabel Barang
    private DefaultTableModel modelTabelBarang;
    private JTable tabelBarang;

    // Keranjang
    private DefaultTableModel modelTabelKeranjang;
    private JTable tabelKeranjang;
    private JLabel lblTotal;
    private JTextField txtJumlah;

    // Pembayaran
    private JTextField txtUangDiterima;
    private JLabel lblKembalian;
    private JTextArea txtStruk;

    // Manajemen Barang
    private JTextField txtKode, txtNama, txtHarga, txtStok;
    private DefaultTableModel modelTabelMgmt;
    private JTable tabelMgmt;

    // Laporan
    private JTextArea txtLaporan;
    private JLabel lblStatusLaporan;

    // Status bar
    private JLabel lblStatus;
    private JLabel lblKoneksi;

    // ===================== WARNA TEMA =====================
    private static final Color BIRU     = new Color(25, 80, 150);
    private static final Color HIJAU    = new Color(40, 130, 70);
    private static final Color MERAH    = new Color(180, 40, 40);
    private static final Color KUNING   = new Color(200, 150, 0);

    // ===================== CONSTRUCTOR =====================

    public MainApp() {
        initUI();
        konekDatabase();
        setVisible(true);
    }

    // ===================== KONEKSI DATABASE =====================

    private void konekDatabase() {
        lblKoneksi.setText(" 🔄 Menghubungkan ke database...");
        lblKoneksi.setForeground(KUNING);

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                return db.connect();
            }

            @Override
            protected void done() {
                try {
                    boolean berhasil = get();
                    if (berhasil) {
                        lblKoneksi.setText(" 🟢 Terhubung ke MySQL XAMPP (db_kasir)");
                        lblKoneksi.setForeground(HIJAU);
                        transaksiAktif = new Transaksi(db.generateIdTransaksi());
                        loadBarangDariDB();
                        
                        // MENAMPILKAN KODE OTOMATIS SAAT PERTAMA KALI TERBANTU KONEK
                        bersihkanFormBarang(); 
                        
                        setStatus("✅ Koneksi berhasil! Data barang dimuat dari database.", true);
                    } else {
                        lblKoneksi.setText(" 🔴 Tidak terhubung ke database");
                        lblKoneksi.setForeground(MERAH);
                        transaksiAktif = new Transaksi();
                        setStatus("❌ Gagal konek ke database. Pastikan XAMPP aktif!", false);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        };
        worker.execute();
    }

    private void loadBarangDariDB() {
        daftarBarang = db.getAllBarang();
        refreshTabelBarang();
        refreshTabelManajemen();
    }

    // ===================== INIT UI =====================

    private void initUI() {
        setTitle("🛒  Aplikasi Kasir — Terhubung MySQL XAMPP");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 720);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 0));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTabbedPane(), BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        // Tutup koneksi saat aplikasi ditutup
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                db.disconnect();
            }
        });
    }

    private JPanel buildHeader() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BIRU);
        panel.setBorder(BorderFactory.createEmptyBorder(10, 15, 10, 15));

        JLabel lblJudul = new JLabel("🛒  APLIKASI KASIR");
        lblJudul.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblJudul.setForeground(Color.WHITE);

        JLabel lblSub = new JLabel("Sistem POS dengan MySQL XAMPP");
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(new Color(200, 220, 255));

        JPanel panelJudul = new JPanel(new GridLayout(2, 1));
        panelJudul.setOpaque(false);
        panelJudul.add(lblJudul);
        panelJudul.add(lblSub);

        lblKoneksi = new JLabel("  🔄 Menginisialisasi...");
        lblKoneksi.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblKoneksi.setForeground(new Color(255, 230, 130));

        panel.add(panelJudul, BorderLayout.WEST);
        panel.add(lblKoneksi, BorderLayout.EAST);

        return panel;
    }

    private JTabbedPane buildTabbedPane() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.addTab("🧾  Transaksi",        buildTabTransaksi());
        tabs.addTab("📦  Kelola Barang",    buildTabManajemenBarang());
        tabs.addTab("📊  Laporan Harian",   buildTabLaporan());
        return tabs;
    }

    private JPanel buildStatusBar() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Color.LIGHT_GRAY));

        lblStatus = new JLabel("  ✅ Sistem siap.");
        lblStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblStatus.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        lblStatus.setForeground(HIJAU);

        panel.add(lblStatus, BorderLayout.CENTER);
        return panel;
    }

    // ===================== TAB TRANSAKSI =====================

    private JPanel buildTabTransaksi() {
        JPanel panel = new JPanel(new GridLayout(1, 3, 8, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(buildPanelDaftarBarang());
        panel.add(buildPanelKeranjang());
        panel.add(buildPanelPembayaran());
        return panel;
    }

    private JPanel buildPanelDaftarBarang() {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setBorder(new TitledBorder("📦  Daftar Barang (dari DB)"));

        String[] kolom = {"Kode", "Nama Barang", "Harga", "Stok"};
        modelTabelBarang = new DefaultTableModel(kolom, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelBarang = new JTable(modelTabelBarang);
        tabelBarang.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabelBarang.setRowHeight(24);
        tabelBarang.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabelBarang.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel panelBawah = new JPanel(new GridLayout(2, 1, 5, 5));
        JPanel panelJumlah = new JPanel(new FlowLayout(FlowLayout.LEFT));
        panelJumlah.add(new JLabel("Jumlah:"));
        txtJumlah = new JTextField("1", 5);
        txtJumlah.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        panelJumlah.add(txtJumlah);

        JButton btnTambah = buatTombol("➕  Tambah ke Keranjang", HIJAU);
        btnTambah.addActionListener(e -> tambahKeKeranjang());

        panelBawah.add(panelJumlah);
        panelBawah.add(btnTambah);

        panel.add(new JScrollPane(tabelBarang), BorderLayout.CENTER);
        panel.add(panelBawah, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildPanelKeranjang() {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setBorder(new TitledBorder("🛒  Keranjang Belanja"));

        String[] kolom = {"Nama Barang", "Harga", "Qty", "Subtotal"};
        modelTabelKeranjang = new DefaultTableModel(kolom, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelKeranjang = new JTable(modelTabelKeranjang);
        tabelKeranjang.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabelKeranjang.setRowHeight(24);
        tabelKeranjang.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        lblTotal = new JLabel("  TOTAL: Rp 0");
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTotal.setForeground(BIRU);
        lblTotal.setBorder(BorderFactory.createEmptyBorder(8, 5, 5, 5));

        JButton btnReset = new JButton("🔄  Reset Transaksi");
        btnReset.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnReset.setForeground(MERAH);
        btnReset.addActionListener(e -> resetTransaksi());

        JPanel panelBawah = new JPanel(new GridLayout(2, 1));
        panelBawah.add(lblTotal);
        panelBawah.add(btnReset);

        panel.add(new JScrollPane(tabelKeranjang), BorderLayout.CENTER);
        panel.add(panelBawah, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildPanelPembayaran() {
        JPanel panel = new JPanel(new BorderLayout(0, 5));
        panel.setBorder(new TitledBorder("💳  Pembayaran & Struk"));

        JPanel form = new JPanel(new GridLayout(4, 2, 5, 8));
        form.setBorder(BorderFactory.createEmptyBorder(8, 5, 8, 5));

        form.add(new JLabel("Uang Diterima (Rp):"));
        txtUangDiterima = new JTextField();
        txtUangDiterima.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        form.add(txtUangDiterima);

        form.add(new JLabel("Kembalian (Rp):"));
        lblKembalian = new JLabel("-");
        lblKembalian.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblKembalian.setForeground(new Color(200, 80, 0));
        form.add(lblKembalian);

        JButton btnBayar = buatTombol("✅  BAYAR & SIMPAN KE DB", BIRU);
        btnBayar.setFont(new Font("Segoe UI", Font.BOLD, 14 ));
        btnBayar.addActionListener(e -> prosesPembayaran());
        form.add(btnBayar);

        JButton btnBaru = new JButton("🆕  Transaksi Baru");
        btnBaru.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        btnBaru.addActionListener(e -> transaksiBaruSetelahBayar());
        form.add(btnBaru);

        txtStruk = new JTextArea();
        txtStruk.setFont(new Font("Courier New", Font.PLAIN, 11));
        txtStruk.setEditable(false);
        txtStruk.setBackground(new Color(250, 250, 245));
        txtStruk.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(txtStruk), BorderLayout.CENTER);
        return panel;
    }

    // ===================== TAB MANAJEMEN BARANG =====================

    private JPanel buildTabManajemenBarang() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Form input
        JPanel panelForm = new JPanel(new GridBagLayout());
        panelForm.setBorder(new TitledBorder("➕  Tambah / Edit Barang"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        String[] labels = {"Kode Barang:", "Nama Barang:", "Harga (Rp):", "Stok:"};
        txtKode  = new JTextField(10); txtNama  = new JTextField(20);
        txtHarga = new JTextField(12); txtStok  = new JTextField(8);
        
        // MEMBUAT INPUTAN KODE MENJADI READ-ONLY AGAR KASIR TIDAK BISA ASAL KETIK
        txtKode.setEditable(false); 
        
        JTextField[] fields = {txtKode, txtNama, txtHarga, txtStok};

        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0; gbc.gridy = i; gbc.weightx = 0;
            panelForm.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1; gbc.weightx = 1;
            fields[i].setFont(new Font("Segoe UI", Font.PLAIN, 13));
            panelForm.add(fields[i], gbc);
        }

        JPanel panelTombolForm = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton btnSimpan = buatTombol("💾  Simpan Barang", HIJAU);
        JButton btnUpdate = buatTombol("✏️  Update Barang", KUNING);
        JButton btnHapus  = buatTombol("🗑  Hapus Barang", MERAH);
        JButton btnBersih = new JButton("🔄  Bersihkan Form");

        btnSimpan.addActionListener(e -> simpanBarangBaru());
        btnUpdate.addActionListener(e -> updateBarang());
        btnHapus.addActionListener(e -> hapusBarang());
        btnBersih.addActionListener(e -> bersihkanFormBarang());

        panelTombolForm.add(btnSimpan);
        panelTombolForm.add(btnUpdate);
        panelTombolForm.add(btnHapus);
        panelTombolForm.add(btnBersih);

        gbc.gridx = 0; gbc.gridy = labels.length; gbc.gridwidth = 2;
        panelForm.add(panelTombolForm, gbc);

        // Tabel manajemen barang
        String[] kolom = {"Kode", "Nama Barang", "Harga", "Stok"};
        modelTabelMgmt = new DefaultTableModel(kolom, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        tabelMgmt = new JTable(modelTabelMgmt);
        tabelMgmt.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        tabelMgmt.setRowHeight(24);
        tabelMgmt.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabelMgmt.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Klik baris tabel → isi form otomatis
        tabelMgmt.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tabelMgmt.getSelectedRow() >= 0) {
                int baris = tabelMgmt.getSelectedRow();
                if (daftarBarang != null && baris < daftarBarang.size()) {
                    Barang b = daftarBarang.get(baris);
                    txtKode.setText(b.getKodeBarang());
                    txtNama.setText(b.getNamaBarang());
                    txtHarga.setText(String.valueOf((int) b.getHarga()));
                    txtStok.setText(String.valueOf(b.getStok()));
                }
            }
        });

        JPanel panelRefresh = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnRefresh = buatTombol("🔄  Refresh Data Barang", BIRU);
        btnRefresh.addActionListener(e -> loadBarangDariDB());
        panelRefresh.add(btnRefresh);

        JPanel panelKanan = new JPanel(new BorderLayout(0, 5));
        panelKanan.setBorder(new TitledBorder("📋  Daftar Barang di Database"));
        panelKanan.add(panelRefresh, BorderLayout.NORTH);
        panelKanan.add(new JScrollPane(tabelMgmt), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, panelForm, panelKanan);
        split.setDividerLocation(380);

        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    // ===================== TAB LAPORAN =====================

    private JPanel buildTabLaporan() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel panelAtas = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));

        JButton btnHariIni = buatTombol("📊  Laporan Hari Ini (dari DB)", BIRU);
        btnHariIni.addActionListener(e -> tampilkanLaporanDB(LocalDate.now()));

        panelAtas.add(btnHariIni);
        panelAtas.add(new JLabel("  atau pilih tanggal:"));

        // Pilih tanggal manual
        JTextField txtTanggal = new JTextField(LocalDate.now().toString(), 12);
        txtTanggal.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        panelAtas.add(txtTanggal);

        JButton btnCariTanggal = buatTombol("🔍  Cari", HIJAU);
        btnCariTanggal.addActionListener(e -> {
            try {
                LocalDate tgl = LocalDate.parse(txtTanggal.getText().trim());
                tampilkanLaporanDB(tgl); // Memperbaiki nama fungsi dari typo bawaan
            } catch (Exception ex) {
                setStatus("⚠️ Format tanggal salah! Gunakan: YYYY-MM-DD (contoh: 2025-01-15)", false);
            }
        });
        panelAtas.add(btnCariTanggal);

        lblStatusLaporan = new JLabel();
        lblStatusLaporan.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        lblStatusLaporan.setForeground(Color.GRAY);
        panelAtas.add(lblStatusLaporan);

        txtLaporan = new JTextArea();
        txtLaporan.setFont(new Font("Courier New", Font.PLAIN, 13));
        txtLaporan.setEditable(false);
        txtLaporan.setBackground(new Color(248, 250, 252));
        txtLaporan.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        txtLaporan.setText("  Klik 'Laporan Hari Ini' untuk memuat data dari database.");

        panel.add(panelAtas, BorderLayout.NORTH);
        panel.add(new JScrollPane(txtLaporan), BorderLayout.CENTER);
        return panel;
    }

    // ===================== LOGIKA TRANSAKSI =====================

    private void tambahKeKeranjang() {
        if (!cekKoneksi()) return;
        int baris = tabelBarang.getSelectedRow();
        if (baris < 0) { setStatus("⚠️ Pilih barang terlebih dahulu!", false); return; }

        int jumlah;
        try {
            jumlah = Integer.parseInt(txtJumlah.getText().trim());
            if (jumlah <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            setStatus("⚠️ Jumlah harus berupa angka positif!", false); return;
        }

        Barang barang = daftarBarang.get(baris);
        boolean ok = transaksiAktif.tambahItem(barang, jumlah);
        if (ok) {
            refreshTabelKeranjang();
            refreshTabelBarang();
            setStatus("✅ " + barang.getNamaBarang() + " x" + jumlah + " ditambahkan.", true);
        } else {
            setStatus("❌ Stok tidak cukup! Stok tersedia: " + barang.getStok(), false);
        }
    }

    private void prosesPembayaran() {
        if (!cekKoneksi()) return;
        if (transaksiAktif.getDaftarItem().isEmpty()) {
            setStatus("⚠️ Keranjang masih kosong!", false); return;
        }

        double uangDiterima;
        try {
            uangDiterima = Double.parseDouble(txtUangDiterima.getText().trim().replace(",", ""));
        } catch (NumberFormatException ex) {
            setStatus("⚠️ Masukkan nominal uang yang valid!", false); return;
        }

        boolean ok = transaksiAktif.prosesPembayaran(uangDiterima);
        if (ok) {
            lblKembalian.setText(String.format("Rp %,.0f", transaksiAktif.getKembalian()));
            txtStruk.setText(transaksiAktif.cetakStruk());

            // Simpan ke database
            boolean tersimpan = db.simpanTransaksi(transaksiAktif);
            if (tersimpan) {
                laporanHarian.tambahTransaksi(transaksiAktif);
                refreshTabelBarang();
                setStatus("✅ Transaksi " + transaksiAktif.getIdTransaksi() + " berhasil disimpan ke database!", true);
            } else {
                setStatus("⚠️ Pembayaran OK tapi gagal simpan ke DB!", false);
            }
        } else {
            setStatus(String.format("❌ Uang kurang! Total: Rp %,.0f", transaksiAktif.getTotalBayar()), false);
        }
    }

    private void resetTransaksi() {
        int k = JOptionPane.showConfirmDialog(this,
                "Reset transaksi sekarang?\nSemua item keranjang dihapus.", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (k == JOptionPane.YES_OPTION) {
            for (Transaksi.ItemTransaksi item : transaksiAktif.getDaftarItem()) {
                item.getBarang().tambahStok(item.getJumlah());
            }
            buatTransaksiBaru();
            setStatus("🔄 Transaksi direset.", true);
        }
    }

    private void transaksiBaruSetelahBayar() {
        if (!transaksiAktif.isSudahSelesai() && !transaksiAktif.getDaftarItem().isEmpty()) {
            int k = JOptionPane.showConfirmDialog(this,
                    "Transaksi belum dibayar. Buat transaksi baru?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
            if (k != JOptionPane.YES_OPTION) return;
            for (Transaksi.ItemTransaksi item : transaksiAktif.getDaftarItem())
                item.getBarang().tambahStok(item.getJumlah());
        }
        buatTransaksiBaru();
        setStatus("🆕 Transaksi baru siap.", true);
    }

    private void buatTransaksiBaru() {
        String idBaru = db.isConnected() ? db.generateIdTransaksi() : null;
        transaksiAktif = idBaru != null ? new Transaksi(idBaru) : new Transaksi();
        refreshTabelKeranjang();
        refreshTabelBarang();
        txtUangDiterima.setText("");
        lblKembalian.setText("-");
        txtStruk.setText("");
    }

    // ===================== LOGIKA MANAJEMEN BARANG =====================

    private void simpanBarangBaru() {
        if (!cekKoneksi()) return;
        Barang b = getBarangDariForm();
        if (b == null) return;

        boolean ok = db.insertBarang(b);
        if (ok) {
            loadBarangDariDB();
            bersihkanFormBarang(); // Memanggil ini membuat kode langsung naik 1 setelah simpan
            setStatus("✅ Barang '" + b.getNamaBarang() + "' berhasil ditambahkan ke database.", true);
        }
    }

    private void updateBarang() {
        if (!cekKoneksi()) return;
        Barang b = getBarangDariForm();
        if (b == null) return;

        boolean ok = db.updateBarang(b);
        if (ok) {
            loadBarangDariDB();
            bersihkanFormBarang();
            setStatus("✅ Barang '" + b.getNamaBarang() + "' berhasil diupdate.", true);
        }
    }

    private void hapusBarang() {
        if (!cekKoneksi()) return;
        String kode = txtKode.getText().trim();
        if (kode.isEmpty()) { setStatus("⚠️ Pilih barang yang ingin dihapus dari tabel!", false); return; }

        int k = JOptionPane.showConfirmDialog(this,
                "Yakin hapus barang kode: " + kode + "?", "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION);
        if (k == JOptionPane.YES_OPTION) {
            boolean ok = db.deleteBarang(kode);
            if (ok) {
                loadBarangDariDB();
                bersihkanFormBarang();
                setStatus("🗑 Barang " + kode + " berhasil dihapus.", true);
            }
        }
    }

    private Barang getBarangDariForm() {
        String kode  = txtKode.getText().trim();
        String nama  = txtNama.getText().trim();
        String hargaStr = txtHarga.getText().trim();
        String stokStr  = txtStok.getText().trim();

        if (kode.isEmpty() || nama.isEmpty() || hargaStr.isEmpty() || stokStr.isEmpty()) {
            setStatus("⚠️ Semua field harus diisi!", false); return null;
        }
        try {
            double harga = Double.parseDouble(hargaStr);
            int stok = Integer.parseInt(stokStr);
            return new Barang(kode, nama, harga, stok);
        } catch (NumberFormatException e) {
            setStatus("⚠️ Harga dan stok harus berupa angka!", false); return null;
        }
    }

    // DISINI LOGIKA UTAMA UNTUK MENGISI KODE OTOMATIS SAAT TOMBOL BERSIH DIKLIK / SETELAH SIMPAN
    private void bersihkanFormBarang() {
        if (db.isConnected()) {
            txtKode.setText(db.generateKodeBarang()); // generate kode otomatis dari database helper kamu
        } else {
            txtKode.setText("");
        }
        txtNama.setText("");
        txtHarga.setText("");
        txtStok.setText("");
        tabelMgmt.clearSelection();
    }

    // ===================== LOGIKA LAPORAN =====================

    private void tampilkanLaporanDB(LocalDate tanggal) {
        if (!cekKoneksi()) return;
        lblStatusLaporan.setText("  ⏳ Memuat dari database...");

        SwingWorker<LaporanHarian, Void> worker = new SwingWorker<>() {
            @Override
            protected LaporanHarian doInBackground() {
                return db.getLaporanHarian(tanggal);
            }
            @Override
            protected void done() {
                try {
                    LaporanHarian laporan = get();
                    txtLaporan.setText(laporan.cetakLaporan());
                    lblStatusLaporan.setText("  (" + laporan.getJumlahTransaksi() + " transaksi)");
                    setStatus("✅ Laporan " + tanggal + " dimuat dari database.", true);
                } catch (Exception e) { e.printStackTrace(); }
            }
        };
        worker.execute();
    }

    // ===================== REFRESH UI =====================

    private void refreshTabelBarang() {
        modelTabelBarang.setRowCount(0);
        if (daftarBarang == null) return;
        for (Barang b : daftarBarang) {
            modelTabelBarang.addRow(new Object[]{
                    b.getKodeBarang(), b.getNamaBarang(),
                    String.format("Rp %,.0f", b.getHarga()), b.getStok()
            });
        }
    }

    private void refreshTabelManajemen() {
        modelTabelMgmt.setRowCount(0);
        if (daftarBarang == null) return;
        for (Barang b : daftarBarang) {
            modelTabelMgmt.addRow(new Object[]{
                    b.getKodeBarang(), b.getNamaBarang(),
                    String.format("Rp %,.0f", b.getHarga()), b.getStok()
            });
        }
    }

    private void refreshTabelKeranjang() {
        modelTabelKeranjang.setRowCount(0);
        for (Transaksi.ItemTransaksi item : transaksiAktif.getDaftarItem()) {
            modelTabelKeranjang.addRow(new Object[]{
                    item.getBarang().getNamaBarang(),
                    String.format("Rp %,.0f", item.getBarang().getHarga()),
                    item.getJumlah(),
                    item.getSubtotalFormatted()
            });
        }
        lblTotal.setText(String.format("  TOTAL: Rp %,.0f", transaksiAktif.getTotalBayar()));
    }

    // ===================== HELPER =====================

    private boolean cekKoneksi() {
        if (!db.isConnected()) {
            setStatus("❌ Database tidak terhubung! Pastikan XAMPP aktif.", false);
            return false;
        }
        return true;
    }

    private void setStatus(String pesan, boolean sukses) {
        lblStatus.setText("  " + pesan);
        lblStatus.setForeground(sukses ? new Color(30, 120, 30) : new Color(160, 30, 30));
    }

    private JButton buatTombol(String teks, Color warna) {
        JButton btn = new JButton(teks);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(warna);
        btn.setForeground(Color.BLACK); 
        btn.setFocusPainted(false);
        return btn;
    }

    // ===================== MAIN =====================

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}
        SwingUtilities.invokeLater(MainApp::new);
    }
}