package org.delcom.ifs25024springbootcodebuddy.domain.exception;

/** Kegagalan layanan AI: konfigurasi kosong, jaringan, status HTTP, atau jawaban tidak valid. */
public class AiServiceException extends DomainException {
    public AiServiceException(String message) {
        super(message);
    }

    public AiServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
