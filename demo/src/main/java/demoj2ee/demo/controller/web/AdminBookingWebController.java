package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Booking;
import demoj2ee.demo.entity.PointsHistory;
import demoj2ee.demo.entity.enums.BookingStatus;
import demoj2ee.demo.entity.enums.PointsTransactionType;
import demoj2ee.demo.repository.BookingRepository;
import demoj2ee.demo.repository.PointsHistoryRepository;
import demoj2ee.demo.repository.ScheduleRepository;
import demoj2ee.demo.repository.UserRepository;
import demoj2ee.demo.service.MailNotificationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/bookings")
public class AdminBookingWebController {

	private static final BigDecimal POINTS_BASE = BigDecimal.valueOf(100000);
	private final BookingRepository bookingRepository;
	private final ScheduleRepository scheduleRepository;
	private final UserRepository userRepository;
	private final PointsHistoryRepository pointsHistoryRepository;
	private final MailNotificationService mailNotificationService;

	public AdminBookingWebController(
			BookingRepository bookingRepository,
			ScheduleRepository scheduleRepository,
			UserRepository userRepository,
			PointsHistoryRepository pointsHistoryRepository,
			MailNotificationService mailNotificationService) {
		this.bookingRepository = bookingRepository;
		this.scheduleRepository = scheduleRepository;
		this.userRepository = userRepository;
		this.pointsHistoryRepository = pointsHistoryRepository;
		this.mailNotificationService = mailNotificationService;
	}

	@GetMapping
	public String list(@RequestParam(required = false) BookingStatus status, Model model) {
		List<Booking> bookings = status == null
				? bookingRepository.findAll().stream().sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt())).toList()
				: bookingRepository.findByStatusOrderByCreatedAtDesc(status);
		model.addAttribute("bookings", bookings);
		model.addAttribute("statuses", Arrays.asList(BookingStatus.values()));
		model.addAttribute("selectedStatus", status);
		return "admin/bookings";
	}

	@GetMapping("/{id}")
	public String detail(@PathVariable Long id, Model model) {
		Booking booking = bookingRepository.findById(id).orElse(null);
		if (booking == null) {
			return "redirect:/admin/bookings?error=notfound";
		}
		model.addAttribute("booking", booking);
		model.addAttribute("statuses", Arrays.asList(BookingStatus.values()));
		return "admin/booking-detail";
	}

	@PostMapping("/{id}/status")
	@Transactional
	public String updateStatus(@PathVariable Long id, @RequestParam BookingStatus status) {
		Booking booking = bookingRepository.findById(id).orElse(null);
		if (booking == null) {
			return "redirect:/admin/bookings?error=notfound";
		}
		BookingStatus oldStatus = booking.getStatus();
		if (oldStatus == BookingStatus.CANCELLED && status != BookingStatus.CANCELLED) {
			return "redirect:/admin/bookings/" + id + "?error=reopen";
		}
		if (oldStatus != BookingStatus.CANCELLED && status == BookingStatus.CANCELLED) {
			int points = booking.getFinalPrice().divide(POINTS_BASE, 0, RoundingMode.DOWN).intValue();
			if (points > 0) {
				booking.getUser().setPoints(Math.max(0, booking.getUser().getPoints() - points));
				userRepository.save(booking.getUser());
				PointsHistory history = new PointsHistory();
				history.setUser(booking.getUser());
				history.setPoints(points);
				history.setType(PointsTransactionType.ADJUST);
				history.setReason("Admin huy booking #" + booking.getId());
				history.setBooking(booking);
				pointsHistoryRepository.save(history);
			}
			booking.getSchedule().setSlots(booking.getSchedule().getSlots() + booking.getPartySize());
			scheduleRepository.save(booking.getSchedule());
		}
		booking.setStatus(status);
		booking.setUpdatedAt(Instant.now());
		bookingRepository.save(booking);
		if (status == BookingStatus.CANCELLED) {
			mailNotificationService.sendBookingCancelled(booking, "ADMIN");
		} else if (oldStatus != status) {
			mailNotificationService.sendBookingStatusChanged(booking, oldStatus, status);
		}
		return "redirect:/admin/bookings/" + id + "?updated=1";
	}
}
