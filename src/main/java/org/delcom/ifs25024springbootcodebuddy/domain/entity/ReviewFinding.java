package org.delcom.ifs25024springbootcodebuddy.domain.entity;

/**
 * Satu temuan hasil review AI. Berupa record agar tidak berubah (immutable).
 *
 * @param severity   tingkat keseriusan
 * @param category   kelompok masalah, mis. "Keamanan" atau "Performa"
 * @param line       nomor baris (mulai dari 1); 0 bila temuan berlaku untuk seluruh kode
 * @param message    penjelasan masalah
 * @param suggestion saran perbaikan; boleh kosong
 */
public record ReviewFinding(Severity severity, String category, int line, String message, String suggestion) {
}
