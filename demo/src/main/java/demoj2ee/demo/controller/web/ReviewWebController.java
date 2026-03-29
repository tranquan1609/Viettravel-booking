package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Review;
import demoj2ee.demo.entity.Tour;
import demoj2ee.demo.entity.User;
import demoj2ee.demo.repository.ReviewRepository;
import demoj2ee.demo.repository.TourRepository;
import demoj2ee.demo.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * TV4 — Đánh giá tour (form test).
 */
@Controller
@RequestMapping("/tours")
public class ReviewWebController {

	private static final String SESSION_USER_ID = "AUTH_USER_ID";
	private final TourRepository tourRepository;
	private final ReviewRepository reviewRepository;
	private final UserRepository userRepository;

	public ReviewWebController(
			TourRepository tourRepository,
			ReviewRepository reviewRepository,
			UserRepository userRepository) {
		this.tourRepository = tourRepository;
		this.reviewRepository = reviewRepository;
		this.userRepository = userRepository;
	}

	private User currentUser(HttpSession session) {
		Object userId = session.getAttribute(SESSION_USER_ID);
		if (!(userId instanceof Long id)) {
			return null;
		}
		return userRepository.findById(id).orElse(null);
	}

	@GetMapping("/{tourId}/reviews/new")
	public String reviewForm(@PathVariable Long tourId, Model model, HttpSession session) {
		if (currentUser(session) == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Tour tour = tourRepository.findById(tourId).orElse(null);
		if (tour == null || !tour.isActive()) {
			return "redirect:/tours";
		}
		model.addAttribute("tour", tour);
		return "review/form";
	}

	@PostMapping("/{tourId}/reviews")
	public String reviewSubmit(
			@PathVariable Long tourId,
			@RequestParam int rating,
			@RequestParam(required = false) String comment,
			HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Tour tour = tourRepository.findById(tourId).orElse(null);
		if (tour == null || !tour.isActive()) {
			return "redirect:/tours";
		}
		int validRating = Math.min(5, Math.max(1, rating));
		Review review = reviewRepository.findByUserIdAndTourId(user.getId(), tourId).orElseGet(Review::new);
		review.setUser(user);
		review.setTour(tour);
		review.setRating(validRating);
		review.setComment(comment);
		review.setUpdatedAt(Instant.now());
		reviewRepository.save(review);
		return "redirect:/tours/" + tourId + "?reviewed=1";
	}
}
