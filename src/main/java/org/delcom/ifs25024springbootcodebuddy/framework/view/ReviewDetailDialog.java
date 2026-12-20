package org.delcom.ifs25024springbootcodebuddy.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import org.delcom.ifs25024springbootcodebuddy.adapter.presenter.ReviewPresenter;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewFinding;

import java.util.List;

/** Dialog detail satu review: ringkasan, daftar temuan, dan kode yang direview. */
final class ReviewDetailDialog {

    private ReviewDetailDialog() {
    }

    /** Membuat tabel temuan yang dipakai di dialog detail dan pratinjau hasil AI. */
    static Grid<ReviewFinding> findingsGrid(ReviewPresenter presenter, List<ReviewFinding> findings,
                                            String height) {
        Grid<ReviewFinding> grid = new Grid<>(ReviewFinding.class, false);
        grid.addColumn(finding -> presenter.formatSeverity(finding.severity()))
                .setHeader("Tingkat").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(ReviewFinding::category).setHeader("Kategori").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(presenter::formatLine).setHeader("Lokasi").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(ReviewFinding::message).setHeader("Masalah").setFlexGrow(1);
        grid.addColumn(ReviewFinding::suggestion).setHeader("Saran").setFlexGrow(1);
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_WRAP_CELL_CONTENT);
        grid.setEmptyStateComponent(new Span("Tidak ada temuan."));
        grid.setHeight(height);
        grid.setItems(findings);
        return grid;
    }

    static void open(CodeReview review, ReviewPresenter presenter) {
        Paragraph meta = new Paragraph(review.getLanguage() + " · " + review.lineCount() + " baris · "
                + presenter.formatCreatedAt(review));
        Span score = new Span("Skor " + presenter.formatScore(review.getScore())
                + " (" + presenter.formatLevel(review.level()) + ")");
        score.addClassName("review-score");
        Paragraph summary = new Paragraph(review.getSummary());

        Pre code = new Pre(review.getSourceCode());
        code.addClassName("code-block");
        // Area yang dapat digulir harus bisa difokuskan dengan keyboard (aksesibilitas).
        code.getElement().setAttribute("tabindex", "0");
        code.getElement().setAttribute("aria-label", "Kode yang direview");

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(review.getTitle());
        dialog.setWidth("820px");
        dialog.setMaxWidth("95vw");
        dialog.setResizable(false);
        dialog.add(new VerticalLayout(
                meta, score, summary,
                new H3("Temuan (" + review.getFindings().size() + ")"),
                findingsGrid(presenter, review.getFindings(), "220px"),
                new H3("Kode"), code));
        Button closeButton = new Button("Tutup", event -> dialog.close());
        closeButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(closeButton);
        dialog.open();
    }
}
