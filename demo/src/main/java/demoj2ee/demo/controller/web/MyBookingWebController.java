package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Booking;
import demoj2ee.demo.entity.PointsHistory;
import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.BookingStatus;
import demoj2ee.demo.entity.enums.PointsTransactionType;
import demoj2ee.demo.repository.BookingRepository;
import demoj2ee.demo.repository.PointsHistoryRepository;
import demoj2ee.demo.repository.ScheduleRepository;
import demoj2ee.demo.repository.UserRepository;
import demoj2ee.demo.service.MailNotificationService;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * TV4 — Lịch sử booking, chi tiết, hủy (view test).
 */
@Controller
@RequestMapping("/me/bookings")
public class MyBookingWebController {

	private static final String SESSION_USER_ID = "AUTH_USER_ID";
	private static final BigDecimal POINTS_BASE = BigDecimal.valueOf(100000);
	private final BookingRepository bookingRepository;
	private final ScheduleRepository scheduleRepository;
	private final PointsHistoryRepository pointsHistoryRepository;
	private final UserRepository userRepository;
	private final MailNotificationService mailNotificationService;

	public MyBookingWebController(
			BookingRepository bookingRepository,
			ScheduleRepository scheduleRepository,
			PointsHistoryRepository pointsHistoryRepository,
			UserRepository userRepository,
			MailNotificationService mailNotificationService) {
		this.bookingRepository = bookingRepository;
		this.scheduleRepository = scheduleRepository;
		this.pointsHistoryRepository = pointsHistoryRepository;
		this.userRepository = userRepository;
		this.mailNotificationService = mailNotificationService;
	}

	private User currentUser(HttpSession session) {
		Object userId = session.getAttribute(SESSION_USER_ID);
		if (!(userId instanceof Long id)) {
			return null;
		}
		return userRepository.findById(id).orElse(null);
	}

	@GetMapping
	public String list(Model model, HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		model.addAttribute("bookings", bookingRepository.findByUserIdOrderByCreatedAtDesc(user.getId()));
		return "booking/my-list";
	}

	@GetMapping("/{id}")
	public String detail(@PathVariable Long id, Model model, HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Booking booking = bookingRepository.findById(id).orElse(null);
		if (booking == null || !booking.getUser().getId().equals(user.getId())) {
			return "redirect:/me/bookings";
		}
		model.addAttribute("booking", booking);
		return "booking/my-detail";
	}

	@PostMapping("/{id}/cancel")
	@Transactional
	public String cancel(@PathVariable Long id, HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Booking booking = bookingRepository.findById(id).orElse(null);
		if (booking == null || !booking.getUser().getId().equals(user.getId())) {
			return "redirect:/me/bookings";
		}
		BookingStatus originalStatus = booking.getStatus();
		if (originalStatus == BookingStatus.COMPLETED) {
			return "redirect:/me/bookings/" + id + "?error=completed";
		}
		if (originalStatus != BookingStatus.CANCELLED) {
			// Chỉ hoàn điểm nếu booking đã THỰC SỰ được thanh toán (CONFIRMED).
			if (originalStatus == BookingStatus.CONFIRMED) {
				int earnedPoints = booking.getFinalPrice().divide(POINTS_BASE, 0, java.math.RoundingMode.DOWN).intValue();
				if (earnedPoints > 0) {
					user.setPoints(Math.max(0, user.getPoints() - earnedPoints));
					userRepository.save(user);
					PointsHistory history = new PointsHistory();
					history.setUser(user);
					history.setPoints(earnedPoints);
					history.setType(PointsTransactionType.REFUND_CANCEL);
					history.setReason("Huy booking #" + booking.getId());
					history.setBooking(booking);
					pointsHistoryRepository.save(history);
				}
			}

			booking.setStatus(BookingStatus.CANCELLED);
			booking.setUpdatedAt(Instant.now());
			booking.getSchedule().setSlots(booking.getSchedule().getSlots() + booking.getPartySize());
			scheduleRepository.save(booking.getSchedule());
			bookingRepository.save(booking);
			if (originalStatus == BookingStatus.CONFIRMED) {
				mailNotificationService.sendBookingCancelled(booking, "USER");
			}
		}
		return "redirect:/me/bookings/" + id + "?cancelled=1";
	}
}
