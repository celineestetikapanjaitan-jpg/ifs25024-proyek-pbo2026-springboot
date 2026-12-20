package org.delcom.ifs25024springbootcodebuddy.domain.exception;

/**
 * Exception yang dilempar ketika entitas dengan ID tertentu tidak ditemukan.
 */
public class EntityNotFoundException extends DomainException {
    private final int id;

    /** Entitas review tidak ditemukan. */
    public EntityNotFoundException(int id) {
        this("Review", id);
    }

    /** Entitas dengan nama tertentu tidak ditemukan. */
    public EntityNotFoundException(String entityName, int id) {
        super(entityName + " dengan ID " + id + " tidak ditemukan.");
        this.id = id;
    }

    public int getId() {
        return id;
    }
}
