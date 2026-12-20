package org.delcom.ifs25024springbootcodebuddy.domain.repository;

import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.AiServiceException;

/** Port layanan AI yang me-review kode sumber dan menghasilkan skor serta temuan. */
public interface ICodeReviewAiService {

    /** Me-review kode; ringkasan tidak pernah kosong dan skor berada di 0 sampai 100. */
    AiReviewResult review(String language, String sourceCode) throws AiServiceException;
}
