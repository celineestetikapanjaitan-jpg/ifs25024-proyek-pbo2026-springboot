package org.delcom.ifs25024springbootcodebuddy.domain.entity;

/** Tingkat keseriusan satu temuan review. Urutan deklarasi dari yang teringan sampai terberat. */
public enum Severity {
    /** Saran kecil atau catatan gaya penulisan. */
    INFO,
    /** Masalah yang sebaiknya diperbaiki. */
    WARNING,
    /** Bug atau celah keamanan yang harus segera diperbaiki. */
    CRITICAL
}
