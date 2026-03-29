package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Booking;
import demoj2ee.demo.entity.Location;
import demoj2ee.demo.entity.Promotion;
import demoj2ee.demo.entity.Review;
import demoj2ee.demo.entity.Tour;
import demoj2ee.demo.entity.enums.BookingStatus;
import demoj2ee.demo.entity.enums.TourCategory;
import demoj2ee.demo.repository.BookingRepository;
import demoj2ee.demo.repository.LocationRepository;
import demoj2ee.demo.repository.PromotionRepository;
import demoj2ee.demo.repository.ReviewRepository;
import demoj2ee.demo.repository.TourRepository;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class WebHomeController {

	private final TourRepository tourRepository;
	private final LocationRepository locationRepository;
	private final BookingRepository bookingRepository;
	private final ReviewRepository reviewRepository;
	private final PromotionRepository promotionRepository;

	public WebHomeController(
			TourRepository tourRepository,
			LocationRepository locationRepository,
			BookingRepository bookingRepository,
			ReviewRepository reviewRepository,
			PromotionRepository promotionRepository) {
		this.tourRepository = tourRepository;
		this.locationRepository = locationRepository;
		this.bookingRepository = bookingRepository;
		this.reviewRepository = reviewRepository;
		this.promotionRepository = promotionRepository;
	}

	@GetMapping("/")
	@Transactional(readOnly = true)
	public String home(Model model) {
		List<Tour> activeTours = tourRepository.findAll().stream().filter(Tour::isActive).toList();
		List<Booking> allBookings = bookingRepository.findAll();
		Set<Long> hotBookingIds = allBookings.stream()
				.filter(b -> b.getStatus() == BookingStatus.CONFIRMED || b.getStatus() == BookingStatus.COMPLETED)
				.filter(b -> b.getSchedule() != null && b.getSchedule().getTour() != null)
				.map(Booking::getId)
				.collect(Collectors.toSet());

		Map<Long, Long> bookingCountByTourId = allBookings.stream()
				.filter(b -> hotBookingIds.contains(b.getId()))
				.collect(Collectors.groupingBy(b -> b.getSchedule().getTour().getId(), Collectors.counting()));

		Map<Long, Long> bookingCountByLocationId = allBookings.stream()
				.filter(b -> hotBookingIds.contains(b.getId()))
				.collect(Collectors.groupingBy(b -> b.getSchedule().getTour().getLocation().getId(), Collectors.counting()));

		List<Tour> featuredTours = activeTours.stream()
				.sorted(Comparator.comparingLong((Tour t) -> bookingCountByTourId.getOrDefault(t.getId(), 0L)).reversed())
				.limit(8)
				.toList();

		List<Location> featuredLocations = locationRepository.findAll().stream()
				.sorted(Comparator.comparingLong((Location l) -> bookingCountByLocationId.getOrDefault(l.getId(), 0L)).reversed())
				.limit(8)
				.toList();
		List<Location> popularDestinations = featuredLocations.stream().limit(4).toList();

		Map<Long, Double> tourAvgRatings = new LinkedHashMap<>();
		Map<Long, Integer> tourReviewCounts = new LinkedHashMap<>();
		for (Tour t : featuredTours) {
			List<Integer> ratings = reviewRepository.findByTourId(t.getId()).stream().map(Review::getRating).toList();
			tourReviewCounts.put(t.getId(), ratings.size());
			double avg = ratings.isEmpty()
					? 0
					: ratings.stream().mapToInt(Integer::intValue).average().orElse(0);
			tourAvgRatings.put(t.getId(), avg);
		}

		Promotion flashPromo = promotionRepository.findAll().stream()
				.filter(Promotion::isActive)
				.filter(p -> p.getExpiryDate().isAfter(Instant.now()))
				.sorted(Comparator.comparing(Promotion::getExpiryDate))
				.findFirst()
				.orElse(null);

		List<Review> homeReviews = reviewRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 10));
		List<Location> allLocations = locationRepository.findAll();

		model.addAttribute("featuredTours", featuredTours);
		model.addAttribute("allLocations", allLocations);
		model.addAttribute("featuredLocations", featuredLocations);
		model.addAttribute("popularDestinations", popularDestinations);
		model.addAttribute("tourBookingCounts", new LinkedHashMap<>(bookingCountByTourId));
		model.addAttribute("locationBookingCounts", new LinkedHashMap<>(bookingCountByLocationId));
		model.addAttribute("tourAvgRatings", tourAvgRatings);
		model.addAttribute("tourReviewCounts", tourReviewCounts);
		model.addAttribute("homeFlashPromotion", flashPromo);
		model.addAttribute("homeReviews", homeReviews);
		model.addAttribute("tourCategories", TourCategory.values());
		model.addAttribute("defaultTourCover", "https://images.unsplash.com/photo-1469854523086-cc02fe5d8800?w=800&q=80");
		model.addAttribute("heroBackground", "https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=1920&q=80");
		return "index";
	}

	@GetMapping("/promotions")
	@Transactional(readOnly = true)
	public String promotions(Model model) {
		List<Promotion> promotions = promotionRepository.findAll().stream()
				.filter(Promotion::isActive)
				.filter(p -> p.getExpiryDate().isAfter(Instant.now()))
				.sorted(Comparator.comparing(Promotion::getExpiryDate))
				.toList();
		model.addAttribute("promotions", promotions);
		return "promotions/list";
	}

	@GetMapping("/contact")
	public String contact() {
		return "contact";
	}

	@PostMapping("/newsletter")
	public String newsletter(@RequestParam(required = false) String email) {
		if (email == null || email.isBlank()) {
			return "redirect:/?newsletter=invalid";
		}
		return "redirect:/?newsletter=ok";
	}
}
