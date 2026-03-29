package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Tour;
import demoj2ee.demo.entity.enums.TourCategory;
import demoj2ee.demo.entity.enums.BookingStatus;
import demoj2ee.demo.repository.BookingRepository;
import demoj2ee.demo.repository.ItineraryDayRepository;
import demoj2ee.demo.repository.LocationRepository;
import demoj2ee.demo.repository.ReviewRepository;
import demoj2ee.demo.repository.TourRepository;
import demoj2ee.demo.util.TourCatalogFilters;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * TV1 — Khám phá tour: danh sách, chi tiết, lọc (form GET), gallery.
 */
@Controller
@RequestMapping("/tours")
public class TourCatalogWebController {
	private static final Pattern SKETCHFAB_MODEL_PATTERN = Pattern.compile(
			"sketchfab\\.com/(?:3d-models/[^/]*-|models/)([a-zA-Z0-9]+)",
			Pattern.CASE_INSENSITIVE);

	private final TourRepository tourRepository;
	private final ReviewRepository reviewRepository;
	private final ItineraryDayRepository itineraryDayRepository;
	private final LocationRepository locationRepository;
	private final BookingRepository bookingRepository;

	public TourCatalogWebController(
			TourRepository tourRepository,
			ReviewRepository reviewRepository,
			ItineraryDayRepository itineraryDayRepository,
			LocationRepository locationRepository,
			BookingRepository bookingRepository) {
		this.tourRepository = tourRepository;
		this.reviewRepository = reviewRepository;
		this.itineraryDayRepository = itineraryDayRepository;
		this.locationRepository = locationRepository;
		this.bookingRepository = bookingRepository;
	}

	@GetMapping
	@Transactional(readOnly = true)
	public String list(
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false) Long locationId,
			@RequestParam(required = false) BigDecimal minPrice,
			@RequestParam(required = false) BigDecimal maxPrice,
			@RequestParam(required = false) String scope,
			@RequestParam(required = false) TourCategory category,
			@RequestParam(required = false) LocalDate departDate,
			@RequestParam(required = false) Integer partySize,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "6") int size,
			Model model) {
		if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
			return "redirect:/tours?error=priceRange";
		}
		final Long effectiveLocationId = (locationId != null && locationId > 0) ? locationId : null;
		int normalizedPage = Math.max(1, page);
		int normalizedSize = Math.max(1, Math.min(24, size));
		List<Tour> filteredTours = tourRepository.findAll().stream()
				.filter(Tour::isActive)
				.filter(t -> keyword == null || keyword.isBlank()
						|| t.getName().toLowerCase(Locale.ROOT).contains(keyword.toLowerCase(Locale.ROOT)))
				.filter(t -> effectiveLocationId == null
						|| (t.getLocation() != null && effectiveLocationId.equals(t.getLocation().getId())))
				.filter(t -> minPrice == null || t.getPrice().compareTo(minPrice) >= 0)
				.filter(t -> maxPrice == null || t.getPrice().compareTo(maxPrice) <= 0)
				.filter(t -> TourCatalogFilters.matchesScope(t, scope))
				.filter(t -> TourCatalogFilters.matchesCategory(t, category))
				.filter(t -> TourCatalogFilters.matchesDepartDate(t, departDate, partySize))
				.toList();
		int totalItems = filteredTours.size();
		int totalPages = Math.max(1, (int) Math.ceil((double) totalItems / normalizedSize));
		int currentPage = Math.min(normalizedPage, totalPages);
		int fromIndex = (currentPage - 1) * normalizedSize;
		int toIndex = Math.min(fromIndex + normalizedSize, totalItems);
		List<Tour> tours = filteredTours.subList(fromIndex, toIndex);
		Map<Long, Integer> remainingSlotsByTour = new HashMap<>();
		for (Tour t : tours) {
			int totalSlots = t.getSchedules() == null
					? 0
					: t.getSchedules().stream()
							.filter(s -> s != null && s.getSlots() > 0)
							.mapToInt(s -> s.getSlots())
							.sum();
			remainingSlotsByTour.put(t.getId(), totalSlots);
		}

		model.addAttribute("tours", tours);
		model.addAttribute("remainingSlotsByTour", remainingSlotsByTour);
		model.addAttribute("keyword", keyword != null ? keyword : "");
		model.addAttribute("locationId", effectiveLocationId);
		model.addAttribute("minPrice", minPrice);
		model.addAttribute("maxPrice", maxPrice);
		model.addAttribute("scope", scope != null ? scope : "");
		model.addAttribute("category", category);
		model.addAttribute("tourCategories", TourCategory.values());
		model.addAttribute("departDate", departDate);
		model.addAttribute("partySize", partySize);
		model.addAttribute("locations", locationRepository.findAll());
		model.addAttribute("page", currentPage);
		model.addAttribute("size", normalizedSize);
		model.addAttribute("totalPages", totalPages);
		model.addAttribute("totalItems", totalItems);
		model.addAttribute("hasPrev", currentPage > 1);
		model.addAttribute("hasNext", currentPage < totalPages);
		model.addAttribute("prevPage", currentPage - 1);
		model.addAttribute("nextPage", currentPage + 1);
		return "tours/list";
	}

	@GetMapping("/{id}")
	public String detail(@PathVariable Long id, Model model) {
		Tour tour = tourRepository.findById(id).orElse(null);
		if (tour == null || !tour.isActive()) {
			return "redirect:/tours";
		}
		model.addAttribute("tour", tour);
		var reviews = reviewRepository.findByTourId(id).stream()
				.sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
				.toList();
		List<Integer> ratings = reviews.stream().map(r -> r.getRating()).toList();
		double avgRating = ratings.isEmpty() ? 0 : ratings.stream().mapToInt(Integer::intValue).average().orElse(0);
		int bookedGuests = bookingRepository.findAll().stream()
				.filter(b -> b.getStatus() == BookingStatus.CONFIRMED || b.getStatus() == BookingStatus.COMPLETED)
				.filter(b -> b.getSchedule() != null && b.getSchedule().getTour() != null && id.equals(b.getSchedule().getTour().getId()))
				.mapToInt(b -> Math.max(0, b.getPartySize()))
				.sum();
		model.addAttribute("reviewCount", ratings.size());
		model.addAttribute("avgRating", avgRating);
		model.addAttribute("reviews", reviews);
		model.addAttribute("bookedGuests", bookedGuests);
		model.addAttribute("itineraryDays", itineraryDayRepository.findByTourIdOrderByDayNumberAsc(id));
		return "tours/detail";
	}

	@GetMapping("/{id}/gallery")
	public String gallery(@PathVariable Long id, Model model) {
		Tour tour = tourRepository.findById(id).orElse(null);
		if (tour == null || !tour.isActive()) {
			return "redirect:/tours";
		}
		model.addAttribute("tour", tour);
		return "tours/gallery";
	}

	@GetMapping("/{id}/preview")
	public String preview(@PathVariable Long id, Model model) {
		Tour tour = tourRepository.findById(id).orElse(null);
		if (tour == null || !tour.isActive()) {
			return "redirect:/tours";
		}
		model.addAttribute("tour", tour);
		model.addAttribute("sketchfabEmbedUrl", buildSketchfabEmbedUrl(tour.getModel3dUrl()));
		return "tours/preview";
	}

	private String buildSketchfabEmbedUrl(String modelUrl) {
		if (modelUrl == null || modelUrl.isBlank()) {
			return null;
		}
		String trimmed = modelUrl.trim();
		Matcher matcher = SKETCHFAB_MODEL_PATTERN.matcher(trimmed);
		if (!matcher.find()) {
			return null;
		}
		String uid = matcher.group(1);
		return "https://sketchfab.com/models/" + uid + "/embed?autostart=1&ui_infos=0&ui_watermark=0";
	}
}
