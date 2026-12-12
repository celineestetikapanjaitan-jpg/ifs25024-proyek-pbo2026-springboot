package org.delcom.ifs25024springbootcodebuddy.domain;

import org.delcom.ifs25024springbootcodebuddy.domain.exception.DomainException;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.EntityNotFoundException;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainTest {

    @Test
    void hashIsSaltedBcrypt() {
        String first = PasswordHasher.hash("12345678");

        assertEquals(60, first.length());
        assertTrue(first.startsWith("$2"));
        assertNotEquals(first, PasswordHasher.hash("12345678")); // salt acak: hash berbeda tiap kali
        assertNotEquals("ef797c8118f02dfb649607dd5d3f8c7623048c9c063d532cc95c5ed7a898a64f", first);
    }

    @Test
    void matchesComparesHash() {
        String hash = PasswordHasher.hash("rahasia");
        assertTrue(PasswordHasher.matches("rahasia", hash));
        assertFalse(PasswordHasher.matches("salah", hash));
        assertNotEquals(PasswordHasher.hash("a"), PasswordHasher.hash("b"));
    }

    @Test
    void privateConstructorCovered() throws Exception {
        Constructor<PasswordHasher> constructor = PasswordHasher.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        constructor.newInstance();
    }

    @Test
    void exceptionsCarryMessages() {
        Throwable cause = new RuntimeException("sebab");
        DomainException withCause = new DomainException("pesan", cause);
        assertEquals("pesan", withCause.getMessage());
        assertSame(cause, withCause.getCause());

        EntityNotFoundException notFound = new EntityNotFoundException(5);
        assertEquals("Review dengan ID 5 tidak ditemukan.", notFound.getMessage());
        assertEquals(5, notFound.getId());
        assertEquals("Pengguna dengan ID 9 tidak ditemukan.", new EntityNotFoundException("Pengguna", 9).getMessage());

        assertInstanceOf(DomainException.class, new ValidationException("x"));
        assertInstanceOf(DomainException.class, notFound);
    }
}
