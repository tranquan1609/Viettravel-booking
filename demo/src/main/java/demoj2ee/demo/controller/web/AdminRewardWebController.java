package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Gift;
import demoj2ee.demo.entity.PointsHistory;
import demoj2ee.demo.entity.RewardRedemption;
import demoj2ee.demo.entity.enums.PointsTransactionType;
import demoj2ee.demo.entity.enums.RedemptionStatus;
import demoj2ee.demo.repository.GiftRepository;
import demoj2ee.demo.repository.PointsHistoryRepository;
import demoj2ee.demo.repository.RewardRedemptionRepository;
import demoj2ee.demo.repository.UserRepository;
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
@RequestMapping("/admin/rewards")
public class AdminRewardWebController {

	private final GiftRepository giftRepository;
	private final RewardRedemptionRepository rewardRedemptionRepository;
	private final PointsHistoryRepository pointsHistoryRepository;
	private final UserRepository userRepository;

	public AdminRewardWebController(
			GiftRepository giftRepository,
			RewardRedemptionRepository rewardRedemptionRepository,
			PointsHistoryRepository pointsHistoryRepository,
			UserRepository userRepository) {
		this.giftRepository = giftRepository;
		this.rewardRedemptionRepository = rewardRedemptionRepository;
		this.pointsHistoryRepository = pointsHistoryRepository;
		this.userRepository = userRepository;
	}

	@GetMapping
	public String redemptions(@RequestParam(required = false) RedemptionStatus status, Model model) {
		List<RewardRedemption> redemptions = status == null
				? rewardRedemptionRepository.findAllByOrderByCreatedAtDesc()
				: rewardRedemptionRepository.findByStatusOrderByCreatedAtDesc(status);
		model.addAttribute("redemptions", redemptions);
		model.addAttribute("statuses", Arrays.asList(RedemptionStatus.values()));
		model.addAttribute("selectedStatus", status);
		return "admin/rewards";
	}

	@PostMapping("/{id}/status")
	@Transactional
	public String updateStatus(@PathVariable Long id, @RequestParam RedemptionStatus status) {
		RewardRedemption redemption = rewardRedemptionRepository.findById(id).orElse(null);
		if (redemption == null) {
			return "redirect:/admin/rewards?error=notfound";
		}
		RedemptionStatus oldStatus = redemption.getStatus();
		if (oldStatus == status) {
			return "redirect:/admin/rewards?updated=1";
		}
		if (oldStatus != RedemptionStatus.CANCELLED && status == RedemptionStatus.CANCELLED) {
			redemption.getUser().setPoints(redemption.getUser().getPoints() + redemption.getPointsSpent());
			userRepository.save(redemption.getUser());
			redemption.getGift().setStock(redemption.getGift().getStock() + 1);
			giftRepository.save(redemption.getGift());

			PointsHistory history = new PointsHistory();
			history.setUser(redemption.getUser());
			history.setPoints(redemption.getPointsSpent());
			history.setType(PointsTransactionType.REFUND_CANCEL);
			history.setReason("Hoan diem doi qua #" + redemption.getId());
			history.setRewardRedemption(redemption);
			pointsHistoryRepository.save(history);
		}
		redemption.setStatus(status);
		rewardRedemptionRepository.save(redemption);
		return "redirect:/admin/rewards?updated=1";
	}
}
