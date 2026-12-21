package org.delcom.ifs25024springbootcodebuddy.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25024springbootcodebuddy.adapter.presenter.ReviewPresenter;
import org.delcom.ifs25024springbootcodebuddy.adapter.storage.FileStorage;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.AiReviewResult;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.ReviewLevelFilter;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Severity;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.SortOption;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.User;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.AiServiceException;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.EntityNotFoundException;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.ValidationException;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.IUserRepository;
import org.delcom.ifs25024springbootcodebuddy.framework.auth.AuthSession;
import org.delcom.ifs25024springbootcodebuddy.usecase.CodeReviewAiUseCase;
import org.delcom.ifs25024springbootcodebuddy.usecase.CodeReviewUseCase;

import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Halaman utama CodeBuddy: riwayat review kode milik user yang sedang login.
 * View hanya memanggil use case dan presenter; tidak ada aturan bisnis di sini.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Review Kode | CodeBuddy")
public class ReviewView extends VerticalLayout implements BeforeEnterObserver {

    private static final String EMPTY_MESSAGE = "Belum ada review!";
    private static final String CANCEL_LABEL = "Batal";

    private final CodeReviewUseCase useCase;
    private final CodeReviewAiUseCase aiUseCase;
    private final ReviewPresenter presenter;
    private final IUserRepository userRepository;
    private final FileStorage fileStorage;

    private final Grid<CodeReview> grid = new Grid<>(CodeReview.class, false);
    private final TextField searchField = new TextField();
    private final ComboBox<SortOption> sortBox = new ComboBox<>();
    private final ComboBox<ReviewLevelFilter> levelBox = new ComboBox<>();
    private final Paragraph statusLabel = new Paragraph();
    private final Span emptyState = new Span(EMPTY_MESSAGE);
    private final Span totalCount = new Span("0");
    private final Span averageLabel = new Span();
    private final Span criticalTotal = new Span();
    private final Span warningTotal = new Span();

    /** User yang sedang login; diisi pada {@link #beforeEnter(BeforeEnterEvent)}. */
    private User currentUser;

    public ReviewView(CodeReviewUseCase useCase, CodeReviewAiUseCase aiUseCase, ReviewPresenter presenter,
                      IUserRepository userRepository, FileStorage fileStorage) {
        this.useCase = useCase;
        this.aiUseCase = aiUseCase;
        this.presenter = presenter;
        this.userRepository = userRepository;
        this.fileStorage = fileStorage;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        getElement().setAttribute("role", "main");

        totalCount.setId("review-total");
        averageLabel.setId("review-average");
        criticalTotal.setId("finding-critical");
        warningTotal.setId("finding-warning");

        configureGrid();
        configureToolbar();
        GridStyles.apply(grid);
        grid.setHeight("100%");
        grid.setMinHeight("320px");
        add(new H2("Review Kode"), buildSummaryCards(), buildToolbar(), statusLabel, grid);
        // Grid mengisi sisa tinggi halaman.
        setFlexGrow(1, grid);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> user = AuthSession.currentUser(userRepository);
        if (user.isEmpty()) {
            event.forwardTo(LoginView.class);
            return;
        }
        currentUser = user.get();
        resetFilters();
    }

    // ---------------------------------------------------------------- ringkasan

    private Div buildSummaryCards() {
        Div summary = new Div(
                createSummaryCard("Total Review", totalCount, "total"),
                createSummaryCard("Rata-rata Skor", averageLabel, "average"),
                createSummaryCard("Temuan Kritis", criticalTotal, "critical"),
                createSummaryCard("Temuan Peringatan", warningTotal, "warning")
        );
        summary.addClassName("summary-cards");
        return summary;
    }

    private Div createSummaryCard(String label, Span value, String kind) {
        Span caption = new Span(label);
        caption.addClassName("summary-caption");
        value.addClassName("summary-value");
        Div card = new Div(caption, value);
        card.addClassNames("summary-card", "summary-" + kind);
        return card;
    }

    private void updateSummary() {
        int userId = currentUser.getId();
        totalCount.setText(String.valueOf(useCase.getReviews(userId).size()));
        averageLabel.setText(presenter.formatScore(useCase.getAverageScore(userId)));
        criticalTotal.setText(String.valueOf(useCase.countFindings(userId, Severity.CRITICAL)));
        warningTotal.setText(String.valueOf(useCase.countFindings(userId, Severity.WARNING)));
    }

    // --------------------------------------------------------------------- grid

    private void configureGrid() {
        grid.addColumn(CodeReview::getId)
                .setHeader("ID")
                .setKey("id")
                .setAutoWidth(true)
                .setFlexGrow(0)
                .setSortable(true)
                .setComparator(Comparator.comparingInt(CodeReview::getId));
        grid.addColumn(CodeReview::getTitle)
                .setHeader("Judul")
                .setKey("title")
                .setFlexGrow(1)
                .setSortable(true)
                .setComparator(Comparator.comparing(CodeReview::getTitle, String.CASE_INSENSITIVE_ORDER));
        grid.addColumn(CodeReview::getLanguage)
                .setHeader("Bahasa")
                .setKey("language")
                .setAutoWidth(true)
                .setSortable(true)
                .setComparator(Comparator.comparing(CodeReview::getLanguage, String.CASE_INSENSITIVE_ORDER));
        grid.addColumn(review -> presenter.formatScore(review.getScore()) + " ("
                        + presenter.formatLevel(review.level()) + ")")
                .setHeader("Skor")
                .setKey("score")
                .setAutoWidth(true)
                .setSortable(true)
                .setComparator(Comparator.comparingInt(CodeReview::getScore));
        grid.addComponentColumn(this::createImageCell)
                .setHeader("Lampiran")
                .setKey("image")
                .setAutoWidth(true)
                .setFlexGrow(0)
                .setSortable(false);
        grid.addColumn(review -> review.getFindings().size())
                .setHeader("Temuan")
                .setKey("findings")
                .setAutoWidth(true)
                .setSortable(true)
                .setComparator(Comparator.comparingInt(review -> review.getFindings().size()));
        grid.addColumn(presenter::formatCreatedAt)
                .setHeader("Waktu")
                .setKey("createdAt")
                .setAutoWidth(true)
                .setSortable(true)
                .setComparator(Comparator.comparing(CodeReview::getCreatedAt));
        grid.addComponentColumn(this::createActionButtons)
                .setHeader("Tindakan")
                .setKey("actions")
                .setAutoWidth(true)
                .setFlexGrow(0)
                .setSortable(false);
        grid.setEmptyStateComponent(emptyState);
    }

    /** Thumbnail lampiran (klik untuk zoom), atau tanda "-" bila review tidak punya gambar. */
    private Component createImageCell(CodeReview review) {
        String url = presenter.uploadUrl(review.getImagePath());
        return url == null ? new Span("-") : ImagePreviewDialog.thumbnail(url, review.getTitle());
    }

    private HorizontalLayout createActionButtons(CodeReview review) {
        Button viewButton = new Button("Lihat", VaadinIcon.EYE.create(),
                event -> ReviewDetailDialog.open(review, presenter));
        viewButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        Button renameButton = new Button("Ubah", VaadinIcon.EDIT.create(),
                event -> openRenameDialog(review));
        renameButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        Button deleteButton = new Button("Hapus", VaadinIcon.TRASH.create(), event -> openDeleteDialog(review));
        deleteButton.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY_INLINE);
        return new HorizontalLayout(viewButton, renameButton, deleteButton);
    }

    // ------------------------------------------------------------------ toolbar

    private void configureToolbar() {
        searchField.setLabel("Judul atau bahasa");
        searchField.setPlaceholder("Cari judul atau bahasa...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);

        levelBox.setLabel("Penilaian");
        levelBox.setItems(ReviewLevelFilter.values());
        levelBox.setItemLabelGenerator(presenter::formatLevelFilter);
        levelBox.setValue(ReviewLevelFilter.ALL);
        levelBox.setAllowCustomValue(false);

        sortBox.setLabel("Urutkan");
        sortBox.setItems(SortOption.values());
        sortBox.setItemLabelGenerator(presenter::formatSortOption);
        sortBox.setValue(SortOption.NEWEST_FIRST);
        sortBox.setAllowCustomValue(false);

        // Listener dipasang setelah nilai awal agar tidak memicu muat data sebelum user login.
        levelBox.addValueChangeListener(event -> reload());
        sortBox.addValueChangeListener(event -> reload());
    }

    private HorizontalLayout buildToolbar() {
        Button searchButton = new Button("Cari", VaadinIcon.SEARCH.create(), event -> reload());
        Button refreshButton = new Button("Muat Ulang", VaadinIcon.REFRESH.create(), event -> resetFilters());
        Button newReviewButton = new Button("Review Kode Baru", VaadinIcon.MAGIC.create(),
                event -> openNewReviewDialog());
        newReviewButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout toolbar = new HorizontalLayout(
                searchField, searchButton, levelBox, sortBox, refreshButton, newReviewButton);
        toolbar.setWidthFull();
        toolbar.addClassName("toolbar");
        toolbar.getStyle().set("flex-wrap", "wrap");
        toolbar.setDefaultVerticalComponentAlignment(Alignment.END);
        return toolbar;
    }

    // ------------------------------------------------------------------- dialog

    /** Merakit dialog: judul di header (berwarna), isi, lalu tombol di footer sebelah kanan. */
    private void buildDialog(Dialog dialog, String title, Component body, Button... footerButtons) {
        dialog.setHeaderTitle(title);
        dialog.setWidth("480px");
        dialog.setMaxWidth("95vw");
        dialog.setResizable(false);
        dialog.add(body);
        dialog.getFooter().add(footerButtons);
    }

    private void openRenameDialog(CodeReview review) {
        TextField titleField = new TextField("Judul");
        titleField.setWidthFull();
        titleField.setValue(review.getTitle());
        UploadField imageUpload = new UploadField("Ganti lampiran gambar (opsional)");

        Dialog dialog = new Dialog();
        Button saveButton = new Button("Simpan", VaadinIcon.CHECK.create(), event -> {
            try {
                useCase.renameReview(currentUser.getId(), review.getId(), titleField.getValue());
                attachUploadedImage(imageUpload, review.getId());
                showSuccess("Review diperbarui.");
                dialog.close();
                reload();
            } catch (ValidationException ex) {
                showError(presenter.showValidationError(ex.getMessage()));
            } catch (EntityNotFoundException ex) {
                showError(presenter.showRemoveFailed(ex.getId()));
            } catch (IOException ex) {
                showError("Gagal menyimpan gambar: " + ex.getMessage());
            }
        });
        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cancelButton = new Button(CANCEL_LABEL, VaadinIcon.CLOSE.create(), event -> dialog.close());
        buildDialog(dialog, "Ubah Review", new VerticalLayout(titleField, imageUpload), cancelButton, saveButton);
        dialog.open();
    }

    private void openDeleteDialog(CodeReview review) {
        Paragraph message = new Paragraph("Yakin ingin menghapus review \"" + review.getTitle()
                + "\" (ID " + review.getId() + ")?");
        Dialog dialog = new Dialog();
        Button confirmButton = new Button("Hapus", VaadinIcon.TRASH.create(), event -> {
            deleteReview(review);
            dialog.close();
        });
        confirmButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        Button cancelButton = new Button(CANCEL_LABEL, VaadinIcon.CLOSE.create(), event -> dialog.close());
        buildDialog(dialog, "Menghapus Review", message, cancelButton, confirmButton);
        dialog.open();
    }

    // --------------------------------------------------------------------- aksi

    private void deleteReview(CodeReview review) {
        try {
            useCase.removeReview(currentUser.getId(), review.getId());
            showSuccess(presenter.showRemoveSuccess());
            reload();
        } catch (EntityNotFoundException ex) {
            showError(presenter.showRemoveFailed(ex.getId()));
        }
    }

    /** Memuat ulang grid sesuai kata kunci, filter penilaian, dan urutan yang sedang dipilih. */
    private void reload() {
        if (currentUser == null) {
            return;
        }
        String keyword = searchField.getValue().trim();
        List<CodeReview> reviews = useCase.listReviews(
                currentUser.getId(), keyword, levelBox.getValue(), sortBox.getValue());
        grid.setItems(reviews);
        updateSummary();
        String title = keyword.isEmpty() ? "Riwayat Review" : "Hasil Pencarian: \"" + keyword + "\"";
        statusLabel.setText(reviews.isEmpty() ? title + " — " + EMPTY_MESSAGE : title);
    }

    /** Mengembalikan pencarian, filter, dan urutan ke bawaan (terbaru lebih dulu). */
    private void resetFilters() {
        searchField.clear();
        levelBox.setValue(ReviewLevelFilter.ALL);
        sortBox.setValue(SortOption.NEWEST_FIRST);
        reload();
    }

    // ------------------------------------------------------------ review dengan AI

    private void openNewReviewDialog() {
        TextField titleField = new TextField("Judul review");
        titleField.setWidthFull();
        titleField.setPlaceholder("Contoh: Validasi form login");

        ComboBox<String> languageBox = new ComboBox<>("Bahasa");
        languageBox.setItems(CodeReviewUseCase.SUPPORTED_LANGUAGES);
        languageBox.setValue(CodeReviewUseCase.SUPPORTED_LANGUAGES.get(0));
        languageBox.setAllowCustomValue(false);
        languageBox.setWidthFull();

        TextArea codeField = new TextArea("Kode yang ingin direview");
        codeField.setWidthFull();
        codeField.setMinHeight("220px");
        codeField.setMaxLength(CodeReviewUseCase.MAX_CODE_LENGTH);
        codeField.setHelperText("Tempel kode di sini (maksimal " + CodeReviewUseCase.MAX_CODE_LENGTH + " karakter).");
        codeField.setPlaceholder("public int bagi(int a, int b) { return a / b; }");

        UploadField imageUpload = new UploadField("Lampiran gambar (opsional, mis. tangkapan layar)");

        ProgressBar progress = new ProgressBar();
        progress.setIndeterminate(true);
        progress.setVisible(false);

        // Pratinjau hasil AI: ringkasan, skor, dan temuan; muncul setelah AI menjawab.
        Paragraph resultSummary = new Paragraph();
        Span resultScore = new Span();
        resultScore.addClassName("review-score");
        Div resultBox = new Div();
        resultBox.setVisible(false);
        AtomicReference<AiReviewResult> reviewed = new AtomicReference<>();

        Dialog dialog = new Dialog();
        Button reviewButton = new Button("Review dengan AI", VaadinIcon.MAGIC.create());
        reviewButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button saveButton = new Button("Simpan ke Riwayat", VaadinIcon.CHECK.create());
        saveButton.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_PRIMARY);
        saveButton.setEnabled(false);

        // Bila kode atau bahasa berubah, hasil lama tidak berlaku lagi.
        Runnable invalidate = () -> {
            reviewed.set(null);
            resultBox.setVisible(false);
            saveButton.setEnabled(false);
        };
        codeField.addValueChangeListener(event -> invalidate.run());
        languageBox.addValueChangeListener(event -> invalidate.run());

        reviewButton.addClickListener(event -> runReview(languageBox.getValue(), codeField.getValue(),
                new ReviewControls(reviewButton, saveButton, progress, resultBox, resultSummary, resultScore),
                reviewed));
        saveButton.addClickListener(event -> {
            try {
                CodeReview saved = aiUseCase.saveReview(currentUser.getId(), titleField.getValue(),
                        languageBox.getValue(), codeField.getValue(), reviewed.get());
                attachUploadedImage(imageUpload, saved.getId());
                showSuccess(presenter.showSaveSuccess(saved));
                dialog.close();
                resetFilters();
            } catch (ValidationException ex) {
                showError(presenter.showValidationError(ex.getMessage()));
            } catch (EntityNotFoundException ex) {
                showError(presenter.showRemoveFailed(ex.getId()));
            } catch (IOException ex) {
                showError("Gagal menyimpan gambar: " + ex.getMessage());
            }
        });
        Button cancelButton = new Button(CANCEL_LABEL, VaadinIcon.CLOSE.create(), event -> dialog.close());

        buildDialog(dialog, "Review Kode Baru",
                new VerticalLayout(titleField, languageBox, codeField, imageUpload, progress, resultBox),
                cancelButton, reviewButton, saveButton);
        dialog.setWidth("780px");
        dialog.open();
    }

    /** Menyimpan gambar yang diunggah (bila ada) ke storage lalu memasangnya pada review. */
    private void attachUploadedImage(UploadField upload, int reviewId) throws IOException, EntityNotFoundException {
        String path = upload.storeIn(fileStorage);
        if (path != null) {
            useCase.attachImage(currentUser.getId(), reviewId, path);
        }
    }

    /** Kumpulan komponen UI yang diperbarui selama proses review berjalan. */
    private record ReviewControls(Button reviewButton, Button saveButton, ProgressBar progress,
                                  Div resultBox, Paragraph resultSummary, Span resultScore) {
    }

    /**
     * Memanggil AI di thread terpisah agar UI tidak terblokir dan ProgressBar tampil;
     * hasilnya dikembalikan ke UI lewat {@link UI#access}, dengan polling selama menunggu.
     */
    private void runReview(String language, String code, ReviewControls controls,
                           AtomicReference<AiReviewResult> reviewed) {
        Button reviewButton = controls.reviewButton();
        Button saveButton = controls.saveButton();
        ProgressBar progress = controls.progress();
        Div resultBox = controls.resultBox();
        Paragraph resultSummary = controls.resultSummary();
        Span resultScore = controls.resultScore();
        UI ui = UI.getCurrent();
        progress.setVisible(true);
        reviewButton.setEnabled(false);
        saveButton.setEnabled(false);
        ui.setPollInterval(500);
        CompletableFuture.runAsync(() -> {
            AiReviewResult review = null;
            String error = null;
            try {
                review = aiUseCase.review(language, code);
            } catch (ValidationException | AiServiceException ex) {
                error = ex.getMessage();
            }
            AiReviewResult result = review;
            String message = error;
            ui.access(() -> {
                ui.setPollInterval(-1);
                progress.setVisible(false);
                reviewButton.setEnabled(true);
                if (result == null) {
                    showError("Gagal me-review kode: " + message);
                    return;
                }
                reviewed.set(result);
                resultSummary.setText(result.summary());
                resultScore.setText("Skor " + presenter.formatScore(result.score()));
                resultBox.removeAll();
                resultBox.add(resultScore, resultSummary,
                        ReviewDetailDialog.findingsGrid(presenter, result.findings(), "200px"));
                resultBox.setVisible(true);
                saveButton.setEnabled(true);
            });
        });
    }

    private void showSuccess(String message) {
        Notification.show(message, 3000, Notification.Position.BOTTOM_START)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    private void showError(String message) {
        Notification.show(message, 4000, Notification.Position.BOTTOM_START)
                .addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
