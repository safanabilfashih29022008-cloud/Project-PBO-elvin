package com.kasir.model;

/**
 * Class Barang - merepresentasikan produk/barang yang dijual di kasir.
 */
public class Barang {

    private String kodeBarang;
    private String namaBarang;
    private double harga;
    private int stok;

    public Barang(String kodeBarang, String namaBarang, double harga, int stok) {
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.harga = harga;
        this.stok = stok;
    }

    // ===================== GETTER & SETTER =====================

    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public double getHarga() { return harga; }
    public void setHarga(double harga) { this.harga = harga; }

    public int getStok() { return stok; }
    public void setStok(int stok) { this.stok = stok; }

    // ===================== METHOD =====================

    public boolean kurangiStok(int jumlah) {
        if (this.stok >= jumlah) {
            this.stok -= jumlah;
            return true;
        }
        return false;
    }

    public void tambahStok(int jumlah) {
        this.stok += jumlah;
    }

    public String getHargaFormatted() {
        return String.format("Rp %,.0f", harga);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - %s (Stok: %d)",
                kodeBarang, namaBarang, getHargaFormatted(), stok);
    }
}
