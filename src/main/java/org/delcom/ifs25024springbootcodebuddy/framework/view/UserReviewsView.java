package org.delcom.ifs25024springbootcodebuddy.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25024springbootcodebuddy.adapter.presenter.ReviewPresenter;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.CodeReview;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.Role;
import org.delcom.ifs25024springbootcodebuddy.domain.entity.User;
import org.delcom.ifs25024springbootcodebuddy.domain.exception.EntityNotFoundException;
import org.delcom.ifs25024springbootcodebuddy.domain.repository.IUserRepository;
import org.delcom.ifs25024springbootcodebuddy.framework.auth.AuthSession;
import org.delcom.ifs25024springbootcodebuddy.usecase.CodeReviewUseCase;
import org.delcom.ifs25024springbootcodebuddy.usecase.UserUseCase;

import java.util.List;
import java.util.Optional;

/** Review milik pengguna lain, hanya-baca (khusus ADMIN). Alamat: /user-reviews?userId=N. */
@Route(value = "user-reviews", layout = MainLayout.class)
@PageTitle("Review Pengguna | CodeBuddy")
public class UserReviewsView extends VerticalLayout implements BeforeEnterObserver {

    private final CodeReviewUseCase reviewUseCase;
    private final UserUseCase userUseCase;
    private final IUserRepository userRepository;
    private final ReviewPresenter presenter;
    private final Grid<CodeReview> grid = new Grid<>(CodeReview.class, false);
    private final Paragraph summary = new Paragraph();

    public UserReviewsView(CodeReviewUseCase reviewUseCase, UserUseCase userUseCase,
                           IUserRepository userRepository, ReviewPresenter presenter) {
        this.reviewUseCase = reviewUseCase;
        this.userUseCase = userUseCase;
        this.userRepository = userRepository;
        this.presenter = presenter;
        getElement().setAttribute("role", "main");

        grid.addColumn(CodeReview::getId).setHeader("ID").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(CodeReview::getTitle).setHeader("Judul").setFlexGrow(1);
        grid.addComponentColumn(review -> {
            String url = presenter.uploadUrl(review.getImagePath());
            return url == null ? new Span("-") : ImagePreviewDialog.thumbnail(url, review.getTitle());
        }).setHeader("Lampiran").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(CodeReview::getLanguage).setHeader("Bahasa").setAutoWidth(true);
        grid.addColumn(review -> presenter.formatScore(review.getScore()) + " ("
                + presenter.formatLevel(review.level()) + ")").setHeader("Skor").setAutoWidth(true);
        grid.addColumn(review -> review.getFindings().size()).setHeader("Temuan").setAutoWidth(true);
        grid.addColumn(presenter::formatCreatedAt).setHeader("Waktu").setAutoWidth(true);
        grid.addComponentColumn(this::detailButton).setHeader("Tindakan").setAutoWidth(true).setFlexGrow(0);
        GridStyles.apply(grid);

        add(new PageCard("Review Pengguna", summary, grid));
    }

    private Component detailButton(CodeReview review) {
        Button open = new Button("Lihat", VaadinIcon.EYE.create(),
                event -> ReviewDetailDialog.open(review, presenter));
        open.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        return open;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Optional<User> viewer = AuthSession.currentUser(userRepository);
        if (viewer.isEmpty()) {
            event.forwardTo(LoginView.class);
            return;
        }
        if (viewer.get().getRole() != Role.ADMIN) {
            event.forwardTo(ReviewView.class);
            return;
        }
        Optional<String> idParam = event.getLocation().getQueryParameters().getSingleParameter("userId");
        try {
            User target = userUseCase.getUser(Integer.parseInt(idParam.orElse("")));
            List<CodeReview> reviews = reviewUseCase.getReviews(target.getId());
            summary.setText(target.getFullName() + " (" + target.getUsername() + ") - "
                    + presenter.showAverage(reviewUseCase.getAverageScore(target.getId())) + " - hanya-baca");
            grid.setItems(reviews);
        } catch (NumberFormatException | EntityNotFoundException ex) {
            event.forwardTo(UsersView.class);
        }
    }
}
