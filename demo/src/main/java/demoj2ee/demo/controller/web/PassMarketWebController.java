package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.TicketPassListing;
import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.PassListingStatus;
import demoj2ee.demo.repository.TicketPassListingRepository;
import demoj2ee.demo.repository.UserRepository;
import demoj2ee.demo.service.PassMarketService;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/pass-market")
public class PassMarketWebController {

	private static final String SESSION_USER_ID = "AUTH_USER_ID";
	private final TicketPassListingRepository ticketPassListingRepository;
	private final UserRepository userRepository;
	private final PassMarketService passMarketService;

	public PassMarketWebController(
			TicketPassListingRepository ticketPassListingRepository,
			UserRepository userRepository,
			PassMarketService passMarketService) {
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

	@GetMapping
	public String index(Model model) {
		List<TicketPassListing> listings =
				ticketPassListingRepository.findAllListedWithDetails(PassListingStatus.LISTED);
		model.addAttribute("listings", listings);
		model.addAttribute("pageTitle", "Khu pass ve");
		return "pass-market/index";
	}

	@GetMapping("/{id}")
	public String detail(@PathVariable Long id, Model model) {
		TicketPassListing listing = ticketPassListingRepository.findByIdWithDetails(id).orElse(null);
		if (listing == null) {
			return "redirect:/pass-market?error=missing";
		}
		model.addAttribute("listing", listing);
		model.addAttribute("maxHint", passMarketService.maxPassPrice(listing.getBooking()));
		model.addAttribute("pageTitle", "Chi tiet pass ve");
		return "pass-market/detail";
	}

	@PostMapping("/{id}/buy")
	public String buy(@PathVariable Long id, HttpSession session) {
		User buyer = currentUser(session);
		if (buyer == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		return passMarketService
				.purchase(id, buyer.getId())
				.map(err -> "redirect:/pass-market/" + id + "?error=" + err)
				.orElse("redirect:/me/bookings?passBought=1");
	}
}
