package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Booking;
import demoj2ee.demo.entity.PointsHistory;
import demoj2ee.demo.entity.Promotion;
import demoj2ee.demo.entity.Payment;
import demoj2ee.demo.entity.Schedule;
import demoj2ee.demo.entity.Tour;
import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.PaymentMethod;
import demoj2ee.demo.entity.enums.PaymentStatus;
import demoj2ee.demo.entity.enums.BookingStatus;
import demoj2ee.demo.entity.enums.PointsTransactionType;
import demoj2ee.demo.entity.enums.PromotionDiscountType;
import demoj2ee.demo.repository.BookingRepository;
import demoj2ee.demo.repository.PointsHistoryRepository;
import demoj2ee.demo.repository.PromotionRepository;
import demoj2ee.demo.repository.PaymentRepository;
import demoj2ee.demo.repository.ScheduleRepository;
import demoj2ee.demo.repository.TourRepository;
import demoj2ee.demo.repository.UserRepository;
import demoj2ee.demo.service.MailNotificationService;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * TV3 — Đặt tour: chọn lịch, mã KM, xác nhận (view test).
 */
@Controller
@RequestMapping("/booking")
public class BookingFlowWebController {

	private static final String SESSION_USER_ID = "AUTH_USER_ID";
	private final TourRepository tourRepository;
	private final ScheduleRepository scheduleRepository;
	private final PromotionRepository promotionRepository;
	private final BookingRepository bookingRepository;
	private final PointsHistoryRepository pointsHistoryRepository;
	private final PaymentRepository paymentRepository;
	private final UserRepository userRepository;
	private final MailNotificationService mailNotificationService;

	public BookingFlowWebController(
			TourRepository tourRepository,
			ScheduleRepository scheduleRepository,
			PromotionRepository promotionRepository,
			BookingRepository bookingRepository,
			PointsHistoryRepository pointsHistoryRepository,
			PaymentRepository paymentRepository,
			UserRepository userRepository,
			MailNotificationService mailNotificationService) {
		this.tourRepository = tourRepository;
		this.scheduleRepository = scheduleRepository;
		this.promotionRepository = promotionRepository;
		this.bookingRepository = bookingRepository;
		this.pointsHistoryRepository = pointsHistoryRepository;
		this.paymentRepository = paymentRepository;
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

	private BigDecimal computeDiscount(Promotion promotion, BigDecimal totalPrice) {
		if (promotion == null) {
			return BigDecimal.ZERO;
		}
		BigDecimal discount;
		if (promotion.getDiscountType() == PromotionDiscountType.PERCENT) {
			discount = totalPrice.multiply(promotion.getDiscountValue())
					.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
			if (promotion.getMaxDiscountAmount() != null && discount.compareTo(promotion.getMaxDiscountAmount()) > 0) {
				discount = promotion.getMaxDiscountAmount();
			}
		} else {
			discount = promotion.getDiscountValue();
		}
		if (discount.compareTo(totalPrice) > 0) {
			return totalPrice;
		}
		return discount.max(BigDecimal.ZERO);
	}

	private Promotion validPromotion(String promoCode, Tour tour, BigDecimal totalPrice) {
		if (promoCode == null || promoCode.isBlank()) {
			return null;
		}
		Promotion p = promotionRepository.findByCodeIgnoreCase(promoCode.trim()).orElse(null);
		if (p == null || !p.isActive() || p.getExpiryDate().isBefore(Instant.now())) {
			return null;
		}
		if (p.getMaxUsages() != null && p.getUsedCount() >= p.getMaxUsages()) {
			return null;
		}
		if (!p.isAppliesToAllTours() && p.getApplicableTours().stream().noneMatch(t -> t.getId().equals(tour.getId()))) {
			return null;
		}
		if (p.getMinOrderAmount() != null && totalPrice.compareTo(p.getMinOrderAmount()) < 0) {
			return null;
		}
		return p;
	}

	@GetMapping("/tour/{tourId}")
	public String selectSchedule(@PathVariable Long tourId, Model model, HttpSession session) {
		if (currentUser(session) == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Tour tour = tourRepository.findById(tourId).orElse(null);
		if (tour == null || !tour.isActive()) {
			return "redirect:/tours";
		}
		model.addAttribute("tour", tour);
		model.addAttribute("schedules", scheduleRepository.findByTourId(tourId));
		return "booking/select-schedule";
	}

	@GetMapping("/tour/{tourId}/promo")
	public String promoStep(@PathVariable Long tourId, @RequestParam(required = false) Long scheduleId, Model model, HttpSession session) {
		if (currentUser(session) == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Tour tour = tourRepository.findById(tourId).orElse(null);
		if (tour == null || !tour.isActive()) {
			return "redirect:/tours";
		}
		model.addAttribute("tour", tour);
		model.addAttribute("scheduleId", scheduleId);
		return "booking/promo";
	}

	@GetMapping("/tour/{tourId}/confirm")
	public String confirm(
			@PathVariable Long tourId,
			@RequestParam Long scheduleId,
			@RequestParam(defaultValue = "1") int partySize,
			@RequestParam(required = false) String promoCode,
			Model model,
			HttpSession session) {
		if (currentUser(session) == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Tour tour = tourRepository.findById(tourId).orElse(null);
		if (tour == null || !tour.isActive()) {
			return "redirect:/tours";
		}
		Schedule schedule = scheduleRepository.findById(scheduleId).orElse(null);
		if (schedule == null || !schedule.getTour().getId().equals(tourId)) {
			return "redirect:/booking/tour/" + tourId + "?error=schedule";
		}
		if (partySize < 1) {
			partySize = 1;
		}
		BigDecimal totalPrice = tour.getPrice().multiply(BigDecimal.valueOf(partySize));
		Promotion promotion = validPromotion(promoCode, tour, totalPrice);
		BigDecimal discount = computeDiscount(promotion, totalPrice);
		BigDecimal finalPrice = totalPrice.subtract(discount);

		model.addAttribute("tour", tour);
		model.addAttribute("schedule", schedule);
		model.addAttribute("scheduleId", scheduleId);
		model.addAttribute("partySize", partySize);
		model.addAttribute("promoCode", promoCode);
		model.addAttribute("totalPrice", totalPrice);
		model.addAttribute("discountAmount", discount);
		model.addAttribute("finalPrice", finalPrice);
		model.addAttribute("promotionApplied", promotion != null);
		return "booking/confirm";
	}

	@PostMapping("/tour/{tourId}/submit")
	@Transactional
	public String submit(
			@PathVariable Long tourId,
			@RequestParam Long scheduleId,
			@RequestParam(defaultValue = "1") int partySize,
			@RequestParam(required = false) String promoCode,
			@RequestParam(required = false) String note,
			HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Tour tour = tourRepository.findById(tourId).orElse(null);
		Schedule schedule = scheduleRepository.findByIdForUpdate(scheduleId).orElse(null);
		if (tour == null || !tour.isActive() || schedule == null || !schedule.getTour().getId().equals(tourId)) {
			return "redirect:/booking/tour/" + tourId + "?error=invalid";
		}
		if (partySize < 1) {
			return "redirect:/booking/tour/" + tourId + "/promo?scheduleId=" + scheduleId + "&error=partySize";
		}
		if (schedule.getSlots() < partySize) {
			return "redirect:/booking/tour/" + tourId + "/promo?scheduleId=" + scheduleId + "&error=slots";
		}
		BigDecimal totalPrice = tour.getPrice().multiply(BigDecimal.valueOf(partySize));
		Promotion promotion = validPromotion(promoCode, tour, totalPrice);
		BigDecimal discount = computeDiscount(promotion, totalPrice);
		BigDecimal finalPrice = totalPrice.subtract(discount);

		Booking booking = new Booking();
		booking.setUser(user);
		booking.setSchedule(schedule);
		booking.setStatus(BookingStatus.PENDING);
		booking.setPartySize(partySize);
		booking.setTotalPrice(totalPrice);
		booking.setDiscountAmount(discount);
		booking.setFinalPrice(finalPrice);
		booking.setPromotion(promotion);
		booking.setContactNote(note);
		bookingRepository.save(booking);

		// Reserve slots ngay khi tao don cho dam bao khong bi overbooking
		schedule.setSlots(schedule.getSlots() - partySize);
		scheduleRepository.save(schedule);

		// Tạo Payment chờ thanh toán (chuyển khoản Momo)
		String transactionRef = "MOMO-" + booking.getId() + "-" + Instant.now().toEpochMilli();
		Payment payment = new Payment();
		payment.setBooking(booking);
		payment.setAmount(finalPrice);
		payment.setMethod(PaymentMethod.BANK_TRANSFER);
		payment.setStatus(PaymentStatus.PENDING);
		payment.setTransactionRef(transactionRef);
		paymentRepository.save(payment);

		// Chuyển sang bước 4 thanh toán
		return "redirect:/booking/payment/" + booking.getId();
	}

	@GetMapping("/payment/{bookingId}")
	public String paymentStep(@PathVariable Long bookingId, HttpSession session, Model model) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Booking booking = bookingRepository.findById(bookingId).orElse(null);
		if (booking == null || booking.getUser() == null || !booking.getUser().getId().equals(user.getId())) {
			return "redirect:/me/bookings";
		}
		if (booking.getStatus() != BookingStatus.PENDING) {
			return "redirect:/me/bookings?error=paidOrCancelled";
		}
		Payment payment = paymentRepository.findByBookingId(bookingId).orElse(null);
		if (payment == null) {
			return "redirect:/me/bookings?error=noPayment";
		}

		model.addAttribute("booking", booking);
		model.addAttribute("payment", payment);
		model.addAttribute("tour", booking.getSchedule() != null ? booking.getSchedule().getTour() : null);
		model.addAttribute("schedule", booking.getSchedule());
		return "booking/pay-momo";
	}

	@PostMapping("/payment/{bookingId}/confirm")
	@Transactional
	public String paymentConfirm(
			@PathVariable Long bookingId,
			@RequestParam(required = false) String paymentCode,
			HttpSession session) {
		return completePayment(bookingId, paymentCode, session);
	}

	@GetMapping("/payment/{bookingId}/confirm")
	@Transactional
	public String paymentConfirmGet(
			@PathVariable Long bookingId,
			@RequestParam(required = false) String paymentCode,
			HttpSession session) {
		return completePayment(bookingId, paymentCode, session);
	}

	private String completePayment(Long bookingId, String paymentCode, HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}

		Booking booking = bookingRepository.findById(bookingId).orElse(null);
		if (booking == null || booking.getUser() == null || !booking.getUser().getId().equals(user.getId())) {
			return "redirect:/me/bookings";
		}
		if (booking.getStatus() != BookingStatus.PENDING) {
			return "redirect:/me/bookings?error=paidOrCancelled";
		}

		Payment payment = paymentRepository.findByBookingId(bookingId).orElse(null);
		if (payment == null) {
			return "redirect:/booking/payment/" + bookingId + "?error=noPayment";
		}
		if (payment.getStatus() != PaymentStatus.PENDING) {
			return "redirect:/me/bookings?error=alreadyPaid";
		}

		if (payment.getTransactionRef() != null && (paymentCode == null || !paymentCode.trim().equals(payment.getTransactionRef()))) {
			return "redirect:/booking/payment/" + bookingId + "?error=codeInvalid";
		}

		payment.setStatus(PaymentStatus.PAID);
		payment.setPaidAt(Instant.now());
		paymentRepository.save(payment);

		booking.setStatus(BookingStatus.CONFIRMED);
		booking.setUpdatedAt(Instant.now());
		bookingRepository.save(booking);

		int earnedPoints = booking.getFinalPrice().divide(BigDecimal.valueOf(100000), 0, RoundingMode.DOWN).intValue();
		if (earnedPoints > 0) {
			user.setPoints(user.getPoints() + earnedPoints);
			userRepository.save(user);
			PointsHistory history = new PointsHistory();
			history.setUser(user);
			history.setPoints(earnedPoints);
			history.setType(PointsTransactionType.EARN);
			history.setReason("Dat tour #" + booking.getId());
			history.setBooking(booking);
			pointsHistoryRepository.save(history);
		}

		Promotion promotion = booking.getPromotion();
		if (promotion != null) {
			promotion.setUsedCount(promotion.getUsedCount() + 1);
			promotionRepository.save(promotion);
		}

		mailNotificationService.sendBookingCreated(booking);
		return "redirect:/me/bookings?created=1";
	}
}
