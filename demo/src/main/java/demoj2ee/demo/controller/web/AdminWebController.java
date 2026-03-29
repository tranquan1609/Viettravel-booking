package demoj2ee.demo.controller.web;

import demoj2ee.demo.repository.LocationRepository;
import demoj2ee.demo.repository.ScheduleRepository;
import demoj2ee.demo.repository.TourRepository;
import demoj2ee.demo.repository.ItineraryDayRepository;
import demoj2ee.demo.repository.BookingRepository;
import demoj2ee.demo.repository.UserRepository;
import demoj2ee.demo.entity.ItineraryDay;
import demoj2ee.demo.entity.Booking;
import demoj2ee.demo.entity.Location;
import demoj2ee.demo.entity.Schedule;
import demoj2ee.demo.entity.Tour;
import demoj2ee.demo.entity.enums.BookingStatus;
import demoj2ee.demo.entity.enums.TourCategory;
import demoj2ee.demo.entity.enums.TourScope;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

/**
 * TV5 — Admin: địa điểm, tour, lịch (trang test; CRUD form sau).
 */
@Controller
@RequestMapping("/admin")
public class AdminWebController {

	private final LocationRepository locationRepository;
	private final TourRepository tourRepository;
	private final ScheduleRepository scheduleRepository;
	private final ItineraryDayRepository itineraryDayRepository;
	private final BookingRepository bookingRepository;
	private final UserRepository userRepository;
	@PersistenceContext
	private EntityManager entityManager;
	private static final Path TOUR_UPLOAD_DIR = Paths.get("uploads", "tours");
	private static final Set<String> MODEL_3D_EXTENSIONS = Set.of(".glb", ".gltf");

	public AdminWebController(
			LocationRepository locationRepository,
			TourRepository tourRepository,
			ScheduleRepository scheduleRepository,
			ItineraryDayRepository itineraryDayRepository,
			BookingRepository bookingRepository,
			UserRepository userRepository) {
		this.locationRepository = locationRepository;
		this.tourRepository = tourRepository;
		this.scheduleRepository = scheduleRepository;
		this.itineraryDayRepository = itineraryDayRepository;
		this.bookingRepository = bookingRepository;
		this.userRepository = userRepository;
	}

	@GetMapping
	public String dashboard(Model model) {
		List<Booking> bookings = bookingRepository.findAll();
		long totalBookings = bookings.size();
		long confirmed = bookings.stream().filter(b -> b.getStatus() == BookingStatus.CONFIRMED).count();
		long completed = bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();
		long cancelled = bookings.stream().filter(b -> b.getStatus() == BookingStatus.CANCELLED).count();
		long pending = bookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count();
		BigDecimal totalRevenue = bookings.stream()
				.filter(b -> b.getStatus() == BookingStatus.CONFIRMED || b.getStatus() == BookingStatus.COMPLETED)
				.map(Booking::getFinalPrice)
				.reduce(BigDecimal.ZERO, BigDecimal::add);

		Map<String, Long> topTours = bookings.stream()
				.filter(b -> b.getSchedule() != null && b.getSchedule().getTour() != null)
				.collect(Collectors.groupingBy(b -> b.getSchedule().getTour().getName(), Collectors.counting()))
				.entrySet()
				.stream()
				.sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
				.limit(5)
				.collect(Collectors.toMap(
						Map.Entry::getKey,
						Map.Entry::getValue,
						(a, b) -> a,
						LinkedHashMap::new));

		List<Booking> recentBookings = bookings.stream()
				.sorted(Comparator.comparing(Booking::getCreatedAt).reversed())
				.limit(8)
				.toList();

		model.addAttribute("totalBookings", totalBookings);
		model.addAttribute("confirmed", confirmed);
		model.addAttribute("completed", completed);
		model.addAttribute("cancelled", cancelled);
		model.addAttribute("pending", pending);
		model.addAttribute("totalRevenue", totalRevenue);
		model.addAttribute("totalUsers", userRepository.count());
		model.addAttribute("totalTours", tourRepository.count());
		model.addAttribute("topTours", topTours);
		model.addAttribute("recentBookings", recentBookings);
		return "admin/index";
	}

	@GetMapping("/locations")
	public String locations(Model model) {
		model.addAttribute("locations", locationRepository.findAll());
		return "admin/locations";
	}

	@GetMapping("/tours")
	public String tours(Model model) {
		model.addAttribute("tours", tourRepository.findAll());
		model.addAttribute("locations", locationRepository.findAll());
		model.addAttribute("tourScopes", TourScope.values());
		model.addAttribute("tourCategories", TourCategory.values());
		return "admin/tours";
	}

	@GetMapping("/schedules")
	public String schedules(Model model) {
		model.addAttribute("schedules", scheduleRepository.findAll());
		model.addAttribute("tours", tourRepository.findAll());
		return "admin/schedules";
	}

	@PostMapping("/locations")
	public String createLocation(
			@RequestParam String name,
			@RequestParam(required = false) String description) {
		if (name == null || name.isBlank()) {
			return "redirect:/admin/locations?error=name";
		}
		Location location = new Location();
		location.setName(name.trim());
		location.setDescription(description);
		locationRepository.save(location);
		return "redirect:/admin/locations?created=1";
	}

	@PostMapping("/locations/{id}/update")
	public String updateLocation(
			@PathVariable Long id,
			@RequestParam String name,
			@RequestParam(required = false) String description) {
		Location location = locationRepository.findById(id).orElse(null);
		if (location == null || name == null || name.isBlank()) {
			return "redirect:/admin/locations?error=invalid";
		}
		location.setName(name.trim());
		location.setDescription(description);
		locationRepository.save(location);
		return "redirect:/admin/locations?updated=1";
	}

	@PostMapping("/locations/{id}/delete")
	@Transactional
	public String deleteLocation(@PathVariable Long id) {
		Location location = locationRepository.findById(id).orElse(null);
		if (location == null) {
			return "redirect:/admin/locations?error=notfound";
		}
		if (!location.getTours().isEmpty()) {
			return "redirect:/admin/locations?error=inuse";
		}
		locationRepository.delete(location);
		return "redirect:/admin/locations?deleted=1";
	}

	@PostMapping("/tours")
	public String createTour(
			@RequestParam String name,
			@RequestParam BigDecimal price,
			@RequestParam Long locationId,
			@RequestParam(defaultValue = "DOMESTIC") TourScope scope,
			@RequestParam(required = false) List<TourCategory> categories,
			@RequestParam(required = false) String description,
			@RequestParam(required = false) String model3dUrl,
			@RequestParam(required = false) String model3dPoster,
			@RequestParam(required = false) MultipartFile coverFile,
			@RequestParam(required = false) MultipartFile model3dFile,
			@RequestParam(required = false) MultipartFile model3dPosterFile,
			@RequestParam(defaultValue = "true") boolean active) {
		Location location = locationRepository.findById(locationId).orElse(null);
		if (location == null) {
			return "redirect:/admin/tours?error=location";
		}
		if (name == null || name.isBlank() || price == null || price.signum() < 0) {
			return "redirect:/admin/tours?error=invalid";
		}
		Tour tour = new Tour();
		tour.setName(name.trim());
		tour.setPrice(price);
		tour.setLocation(location);
		tour.setScope(scope);
		tour.setCategories(categories == null ? new LinkedHashSet<>() : new LinkedHashSet<>(categories));
		tour.setDescription(description);
		tour.setModel3dUrl(firstNonNull(storeModel3dFile(model3dFile), cleanOptional(model3dUrl)));
		tour.setModel3dPoster(firstNonNull(storeModel3dPosterFile(model3dPosterFile), cleanOptional(model3dPoster)));
		tour.setCoverImage(storeCoverImage(coverFile));
		tour.setActive(active);
		tourRepository.save(tour);
		return "redirect:/admin/tours?created=1";
	}

	@PostMapping("/tours/{id}/update")
	public String updateTour(
			@PathVariable Long id,
			@RequestParam String name,
			@RequestParam BigDecimal price,
			@RequestParam Long locationId,
			@RequestParam(defaultValue = "DOMESTIC") TourScope scope,
			@RequestParam(required = false) List<TourCategory> categories,
			@RequestParam(required = false) String description,
			@RequestParam(required = false) String model3dUrl,
			@RequestParam(required = false) String model3dPoster,
			@RequestParam(required = false) MultipartFile coverFile,
			@RequestParam(required = false) MultipartFile model3dFile,
			@RequestParam(required = false) MultipartFile model3dPosterFile,
			@RequestParam(defaultValue = "false") boolean active) {
		Tour tour = tourRepository.findById(id).orElse(null);
		Location location = locationRepository.findById(locationId).orElse(null);
		if (tour == null || location == null || name == null || name.isBlank() || price == null || price.signum() < 0) {
			return "redirect:/admin/tours?error=invalid";
		}
		tour.setName(name.trim());
		tour.setPrice(price);
		tour.setLocation(location);
		tour.setScope(scope);
		tour.setCategories(categories == null ? new LinkedHashSet<>() : new LinkedHashSet<>(categories));
		tour.setDescription(description);
		String uploadedModel = storeModel3dFile(model3dFile);
		tour.setModel3dUrl(uploadedModel != null ? uploadedModel : cleanOptional(model3dUrl));
		String uploadedPoster = storeModel3dPosterFile(model3dPosterFile);
		tour.setModel3dPoster(uploadedPoster != null ? uploadedPoster : cleanOptional(model3dPoster));
		String uploadedCover = storeCoverImage(coverFile);
		if (uploadedCover != null) {
			tour.setCoverImage(uploadedCover);
		}
		tour.setActive(active);
		tourRepository.save(tour);
		return "redirect:/admin/tours?updated=1";
	}

	private String cleanOptional(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	private static String firstNonNull(String a, String b) {
		return a != null ? a : b;
	}

	/** Luu file .glb / .gltf vao uploads/tours, tra ve URL tuong doi /uploads/tours/... */
	private String storeModel3dFile(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			return null;
		}
		String original = StringUtils.cleanPath(file.getOriginalFilename());
		String ext = extension(original).toLowerCase(Locale.ROOT);
		if (!MODEL_3D_EXTENSIONS.contains(ext)) {
			return null;
		}
		String fileName = "model3d-" + UUID.randomUUID().toString().replace("-", "") + ext;
		try {
			Files.createDirectories(TOUR_UPLOAD_DIR);
			Path target = TOUR_UPLOAD_DIR.resolve(fileName);
			file.transferTo(target);
			return "/uploads/tours/" + fileName;
		} catch (IOException ex) {
			return null;
		}
	}

	private String storeModel3dPosterFile(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			return null;
		}
		String original = StringUtils.cleanPath(file.getOriginalFilename());
		String ext = extension(original);
		if (ext.isEmpty()) {
			return null;
		}
		String fileName = "poster3d-" + UUID.randomUUID().toString().replace("-", "") + ext;
		try {
			Files.createDirectories(TOUR_UPLOAD_DIR);
			Path target = TOUR_UPLOAD_DIR.resolve(fileName);
			file.transferTo(target);
			return "/uploads/tours/" + fileName;
		} catch (IOException ex) {
			return null;
		}
	}

	private static String extension(String filename) {
		if (filename == null) {
			return "";
		}
		int dot = filename.lastIndexOf('.');
		return dot >= 0 ? filename.substring(dot) : "";
	}

	private String storeCoverImage(MultipartFile coverFile) {
		if (coverFile == null || coverFile.isEmpty()) {
			return null;
		}
		String original = StringUtils.cleanPath(coverFile.getOriginalFilename());
		String ext = "";
		int dot = original.lastIndexOf('.');
		if (dot >= 0) {
			ext = original.substring(dot);
		}
		String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
		try {
			Files.createDirectories(TOUR_UPLOAD_DIR);
			Path target = TOUR_UPLOAD_DIR.resolve(fileName);
			coverFile.transferTo(target);
			return "/uploads/tours/" + fileName;
		} catch (IOException ex) {
			return null;
		}
	}

	@PostMapping("/tours/{id}/delete")
	public String deleteTour(@PathVariable Long id) {
		Tour tour = tourRepository.findById(id).orElse(null);
		if (tour == null) {
			return "redirect:/admin/tours?error=notfound";
		}
		if (!tour.getSchedules().isEmpty()) {
			return "redirect:/admin/tours?error=inuse";
		}
		tourRepository.delete(tour);
		return "redirect:/admin/tours?deleted=1";
	}

	@GetMapping("/tours/{id}/itinerary")
	public String itinerary(@PathVariable Long id, Model model) {
		Tour tour = tourRepository.findById(id).orElse(null);
		if (tour == null) {
			return "redirect:/admin/tours?error=notfound";
		}
		model.addAttribute("tour", tour);
		model.addAttribute("itineraryDays", itineraryDayRepository.findByTourIdOrderByDayNumberAsc(id));
		return "admin/itinerary";
	}

	@PostMapping("/tours/{id}/itinerary")
	public String createItineraryDay(
			@PathVariable Long id,
			@RequestParam int dayNumber,
			@RequestParam String title,
			@RequestParam(required = false) String content) {
		Tour tour = tourRepository.findById(id).orElse(null);
		if (tour == null || dayNumber < 1 || title == null || title.isBlank()) {
			return "redirect:/admin/tours/" + id + "/itinerary?error=invalid";
		}
		ItineraryDay day = new ItineraryDay();
		day.setTour(tour);
		day.setDayNumber(dayNumber);
		day.setTitle(title.trim());
		day.setContent(content);
		itineraryDayRepository.save(day);
		return "redirect:/admin/tours/" + id + "/itinerary?created=1";
	}

	@PostMapping("/tours/{tourId}/itinerary/{dayId}/update")
	public String updateItineraryDay(
			@PathVariable Long tourId,
			@PathVariable Long dayId,
			@RequestParam int dayNumber,
			@RequestParam String title,
			@RequestParam(required = false) String content) {
		ItineraryDay day = itineraryDayRepository.findById(dayId).orElse(null);
		if (day == null || day.getTour() == null || !day.getTour().getId().equals(tourId) || dayNumber < 1 || title == null || title.isBlank()) {
			return "redirect:/admin/tours/" + tourId + "/itinerary?error=invalid";
		}
		day.setDayNumber(dayNumber);
		day.setTitle(title.trim());
		day.setContent(content);
		itineraryDayRepository.save(day);
		return "redirect:/admin/tours/" + tourId + "/itinerary?updated=1";
	}

	@PostMapping("/tours/{tourId}/itinerary/{dayId}/delete")
	public String deleteItineraryDay(@PathVariable Long tourId, @PathVariable Long dayId) {
		ItineraryDay day = itineraryDayRepository.findById(dayId).orElse(null);
		if (day == null || day.getTour() == null || !day.getTour().getId().equals(tourId)) {
			return "redirect:/admin/tours/" + tourId + "/itinerary?error=notfound";
		}
		itineraryDayRepository.delete(day);
		return "redirect:/admin/tours/" + tourId + "/itinerary?deleted=1";
	}

	@PostMapping("/schedules")
	public String createSchedule(
			@RequestParam String tourId,
			@RequestParam(required = false) LocalDate startDate,
			@RequestParam(required = false) LocalDate endDate,
			@RequestParam String slots,
			@RequestParam(required = false) String note) {
		Long parsedTourId = parseLong(tourId);
		Integer parsedSlots = parseInteger(slots);
		Tour tour = parsedTourId == null ? null : tourRepository.findById(parsedTourId).orElse(null);
		if (tour == null || startDate == null || endDate == null || endDate.isBefore(startDate) || parsedSlots == null || parsedSlots < 0) {
			return "redirect:/admin/schedules?error=1";
		}
		Schedule schedule = new Schedule();
		schedule.setTour(tour);
		schedule.setStartDate(startDate);
		schedule.setEndDate(endDate);
		schedule.setSlots(parsedSlots);
		schedule.setNote(note);
		scheduleRepository.save(schedule);
		return "redirect:/admin/schedules?created=1";
	}

	@PostMapping("/schedules/{id}/update")
	public String updateSchedule(
			@PathVariable Long id,
			@RequestParam String tourId,
			@RequestParam(required = false) LocalDate startDate,
			@RequestParam(required = false) LocalDate endDate,
			@RequestParam String slots,
			@RequestParam(required = false) String note) {
		Schedule schedule = scheduleRepository.findById(id).orElse(null);
		Long parsedTourId = parseLong(tourId);
		Integer parsedSlots = parseInteger(slots);
		Tour tour = parsedTourId == null ? null : tourRepository.findById(parsedTourId).orElse(null);
		if (schedule == null || tour == null || startDate == null || endDate == null || endDate.isBefore(startDate) || parsedSlots == null || parsedSlots < 0) {
			return "redirect:/admin/schedules?error=invalid";
		}
		schedule.setTour(tour);
		schedule.setStartDate(startDate);
		schedule.setEndDate(endDate);
		schedule.setSlots(parsedSlots);
		schedule.setNote(note);
		scheduleRepository.save(schedule);
		return "redirect:/admin/schedules?updated=1";
	}

	private Long parseLong(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Long.parseLong(value);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private Integer parseInteger(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Integer.parseInt(value);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	@PostMapping("/schedules/{id}/delete")
	public String deleteSchedule(@PathVariable Long id) {
		Schedule schedule = scheduleRepository.findById(id).orElse(null);
		if (schedule == null) {
			return "redirect:/admin/schedules?error=notfound";
		}
		entityManager.createQuery("delete from Booking b where b.schedule.id = :scheduleId")
				.setParameter("scheduleId", id)
				.executeUpdate();
		scheduleRepository.delete(schedule);
		return "redirect:/admin/schedules?deleted=1";
	}
}
