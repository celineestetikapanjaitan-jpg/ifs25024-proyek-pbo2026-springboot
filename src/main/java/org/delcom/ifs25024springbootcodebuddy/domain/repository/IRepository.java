package org.delcom.ifs25024springbootcodebuddy.domain.repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Kontrak Generic Repository Port untuk operasi CRUD dan pencarian.
 *
 * @param <T>  tipe entitas domain
 * @param <K>  tipe data identifier entitas
 */
public interface IRepository<T, K> {
    /** Mengambil semua data entitas. */
    List<T> findAll();

    /** Mencari satu entitas berdasarkan ID. */
    Optional<T> findById(K id);

    /** Menyimpan entitas baru. */
    T save(T entity);

    /** Menghapus entitas berdasarkan ID. Mengembalikan true jika berhasil dihapus. */
    boolean deleteById(K id);

    /** Menyimpan perubahan entitas yang sudah ada (profil, foto, jumlah, dan sebagainya). */
    void update(T entity);

    /** Mencari daftar entitas yang memenuhi predikat kriteria tertentu. */
    List<T> findBy(Predicate<T> predicate);
}
