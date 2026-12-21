package org.delcom.ifs25024springbootcodebuddy.domain;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Hash dan verifikasi password memakai BCrypt: hash lambat dengan salt acak per password
 * (hasil 60 karakter), sehingga tahan brute-force dan rainbow table. Jangan memakai SHA-256 atau MD5.
 */
public final class PasswordHasher {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    private PasswordHasher() {
    }

    /** Menghasilkan hash BCrypt dari password polos; salt dibuat otomatis, sehingga hasilnya selalu berbeda. */
    public static String hash(String rawPassword) {
        return ENCODER.encode(rawPassword);
    }

    /** Memeriksa apakah password polos cocok dengan hash tersimpan. */
    public static boolean matches(String rawPassword, String hash) {
        return ENCODER.matches(rawPassword, hash);
    }
}
