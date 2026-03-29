package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Booking;
import demoj2ee.demo.entity.TicketPass;
import demoj2ee.demo.entity.TicketPassListing;
import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.BookingStatus;
import demoj2ee.demo.entity.enums.PassListingStatus;
import demoj2ee.demo.repository.BookingRepository;
import demoj2ee.demo.repository.TicketPassListingRepository;
import demoj2ee.demo.repository.TicketPassRepository;
import demoj2ee.demo.repository.UserRepository;
import demoj2ee.demo.service.PassMarketService.ListForSaleResult;
import demoj2ee.demo.service.PassMarketService;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/me/bookings")
public class TicketPassWebController {

	private static final String SESSION_USER_ID = "AUTH_USER_ID";
	private final BookingRepository bookingRepository;
	private final TicketPassRepository ticketPassRepository;
	private final TicketPassListingRepository ticketPassListingRepository;
	private final UserRepository userRepository;
	private final PassMarketService passMarketService;

	public TicketPassWebController(
			BookingRepository bookingRepository,
			TicketPassRepository ticketPassRepository,
			TicketPassListingRepository ticketPassListingRepository,
			UserRepository userRepository,
			PassMarketService passMarketService) {
		this.bookingRepository = bookingRepository;
		this.ticketPassRepository = ticketPassRepository;
		this.ticketPassListingRepository = ticketPassListingRepository;
		this.userRepository = userRepository;
		this.passMarketService = passMarketService;
	}

	private User currentUser(HttpSession session) {
		Object userId = session.getAttribute(SESSION_USER_ID);
		if (!(userId instanceof Long id)) {
			return null;
		}
		return userRepository.findById(id).orElse(null);
	}

	@GetMapping("/{id}/ticket")
	@Transactional
	public String ticket(@PathVariable Long id, HttpSession session, Model model) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Booking booking = bookingRepository.findById(id).orElse(null);
		if (booking == null || !booking.getUser().getId().equals(user.getId())) {
			return "redirect:/me/bookings";
		}
		if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.COMPLETED) {
			return "redirect:/me/bookings/" + id + "?error=ticketStatus";
		}
		TicketPass pass = ticketPassRepository.findByBookingId(id).orElseGet(() -> {
			TicketPass p = new TicketPass();
			p.setBooking(booking);
			p.setOwner(user);
			p.setPassCode("PASS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
			return ticketPassRepository.save(p);
		});
		TicketPassListing activeListing =
				ticketPassListingRepository.findByBooking_IdAndStatus(id, PassListingStatus.LISTED).orElse(null);
		model.addAttribute("booking", booking);
		model.addAttribute("ticketPass", pass);
		model.addAttribute("activeListing", activeListing);
		model.addAttribute("maxPassPrice", passMarketService.maxPassPrice(booking));
		model.addAttribute("passPriceCeilingRows", passMarketService.maxPassPriceRows(booking));
		return "booking/ticket";
	}

	@PostMapping("/{id}/ticket/list")
	public String listForSale(
			@PathVariable Long id,
			@RequestParam String listPrice,
			@RequestParam(required = false) Integer passQuantity,
			HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Booking b = bookingRepository.findById(id).orElse(null);
		if (b == null || !b.getUser().getId().equals(user.getId())) {
			return "redirect:/me/bookings";
		}
		int qty = passQuantity != null ? passQuantity : b.getPartySize();
		BigDecimal price;
		try {
			price = new BigDecimal(listPrice.trim().replace(",", ""));
		} catch (Exception ex) {
			return "redirect:/me/bookings/" + id + "/ticket?error=price";
		}
		PassMarketService.ListForSaleResult result = passMarketService.listForSale(id, user, price, qty);
		if (!result.isOk()) {
			return "redirect:/me/bookings/" + id + "/ticket?error=" + result.errorCode();
		}
		return "redirect:/me/bookings/" + result.redirectBookingId() + "/ticket?listed=1";
	}

	@PostMapping("/{id}/ticket/unlist")
	public String unlist(@PathVariable Long id, HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		return passMarketService
				.cancelListing(id, user)
				.map(err -> "redirect:/me/bookings/" + id + "/ticket?error=" + err)
				.orElse("redirect:/me/bookings/" + id + "/ticket?unlisted=1");
	}
}
