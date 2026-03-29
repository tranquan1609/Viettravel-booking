package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Gift;
import demoj2ee.demo.entity.PointsHistory;
import demoj2ee.demo.entity.RewardRedemption;
import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.PointsTransactionType;
import demoj2ee.demo.repository.GiftRepository;
import demoj2ee.demo.repository.PointsHistoryRepository;
import demoj2ee.demo.repository.RewardRedemptionRepository;
import demoj2ee.demo.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/me/rewards")
public class RewardWebController {

	private static final String SESSION_USER_ID = "AUTH_USER_ID";
	private final GiftRepository giftRepository;
	private final RewardRedemptionRepository rewardRedemptionRepository;
	private final PointsHistoryRepository pointsHistoryRepository;
	private final UserRepository userRepository;

	public RewardWebController(
			GiftRepository giftRepository,
			RewardRedemptionRepository rewardRedemptionRepository,
			PointsHistoryRepository pointsHistoryRepository,
			UserRepository userRepository) {
		this.giftRepository = giftRepository;
		this.rewardRedemptionRepository = rewardRedemptionRepository;
		this.pointsHistoryRepository = pointsHistoryRepository;
		this.userRepository = userRepository;
	}

	private User currentUser(HttpSession session) {
		Object userId = session.getAttribute(SESSION_USER_ID);
		if (!(userId instanceof Long id)) {
			return null;
		}
		return userRepository.findById(id).orElse(null);
	}

	@GetMapping
	public String rewards(Model model, HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		model.addAttribute("me", user);
		model.addAttribute("gifts", giftRepository.findByActiveTrue());
		model.addAttribute("redemptions", rewardRedemptionRepository.findByUserIdOrderByCreatedAtDesc(user.getId()));
		return "user/rewards";
	}

	@PostMapping("/redeem")
	@Transactional
	public String redeem(
			@RequestParam Long giftId,
			@RequestParam(required = false) String deliveryNote,
			HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		Gift gift = giftRepository.findById(giftId).orElse(null);
		if (gift == null || !gift.isActive() || gift.getStock() <= 0) {
			return "redirect:/me/rewards?error=gift";
		}
		if (user.getPoints() < gift.getPointsCost()) {
			return "redirect:/me/rewards?error=points";
		}

		user.setPoints(user.getPoints() - gift.getPointsCost());
		userRepository.save(user);

		gift.setStock(gift.getStock() - 1);
		giftRepository.save(gift);

		RewardRedemption redemption = new RewardRedemption();
		redemption.setUser(user);
		redemption.setGift(gift);
		redemption.setPointsSpent(gift.getPointsCost());
		redemption.setDeliveryNote(deliveryNote);
		rewardRedemptionRepository.save(redemption);

		PointsHistory history = new PointsHistory();
		history.setUser(user);
		history.setPoints(gift.getPointsCost());
		history.setType(PointsTransactionType.REDEEM);
		history.setReason("Doi qua: " + gift.getName());
		history.setRewardRedemption(redemption);
		pointsHistoryRepository.save(history);
		return "redirect:/me/rewards?redeemed=1";
	}
}
