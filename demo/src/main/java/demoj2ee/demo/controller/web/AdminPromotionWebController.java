package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.Promotion;
import demoj2ee.demo.entity.Tour;
import demoj2ee.demo.entity.enums.PromotionDiscountType;
import demoj2ee.demo.repository.PromotionRepository;
import demoj2ee.demo.repository.TourRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/promotions")
public class AdminPromotionWebController {

	private final PromotionRepository promotionRepository;
	private final TourRepository tourRepository;

	public AdminPromotionWebController(PromotionRepository promotionRepository, TourRepository tourRepository) {
		this.promotionRepository = promotionRepository;
		this.tourRepository = tourRepository;
	}

	private Instant parseExpiry(String expiryDateInput) {
		if (expiryDateInput == null || expiryDateInput.isBlank()) {
			return null;
		}
		try {
			return LocalDateTime.parse(expiryDateInput).atZone(ZoneId.systemDefault()).toInstant();
		} catch (DateTimeParseException ex) {
			try {
				return Instant.parse(expiryDateInput);
			} catch (DateTimeParseException ignored) {
				return null;
			}
		}
	}

	@GetMapping
	public String list(Model model) {
		model.addAttribute("promotions", promotionRepository.findAll());
		model.addAttribute("tours", tourRepository.findAll());
		model.addAttribute("discountTypes", Arrays.asList(PromotionDiscountType.values()));
		return "admin/promotions";
	}

	@PostMapping
	@Transactional
	public String create(
			@RequestParam String code,
			@RequestParam PromotionDiscountType discountType,
			@RequestParam BigDecimal discountValue,
			@RequestParam String expiryDate,
			@RequestParam(defaultValue = "false") boolean active,
			@RequestParam(defaultValue = "false") boolean appliesToAllTours,
			@RequestParam(required = false) BigDecimal minOrderAmount,
			@RequestParam(required = false) BigDecimal maxDiscountAmount,
			@RequestParam(required = false) Integer maxUsages,
			@RequestParam(required = false) List<Long> tourIds) {
		Instant expiryInstant = parseExpiry(expiryDate);
		if (code == null || code.isBlank() || discountValue == null || discountValue.signum() <= 0 || expiryInstant == null) {
			return "redirect:/admin/promotions?error=invalid";
		}
		if (promotionRepository.findByCodeIgnoreCase(code.trim()).isPresent()) {
			return "redirect:/admin/promotions?error=duplicate";
		}
		Promotion promotion = new Promotion();
		promotion.setCode(code.trim().toUpperCase());
		promotion.setDiscountType(discountType);
		promotion.setDiscountValue(discountValue);
		promotion.setExpiryDate(expiryInstant);
		promotion.setActive(active);
		promotion.setAppliesToAllTours(appliesToAllTours);
		promotion.setMinOrderAmount(minOrderAmount);
		promotion.setMaxDiscountAmount(maxDiscountAmount);
		promotion.setMaxUsages(maxUsages);
		if (!appliesToAllTours && tourIds != null && !tourIds.isEmpty()) {
			Set<Tour> tours = new HashSet<>(tourRepository.findAllById(tourIds));
			promotion.getApplicableTours().clear();
			promotion.getApplicableTours().addAll(tours);
		}
		promotionRepository.save(promotion);
		return "redirect:/admin/promotions?created=1";
	}

	@PostMapping("/{id}/update")
	@Transactional
	public String update(
			@PathVariable Long id,
			@RequestParam PromotionDiscountType discountType,
			@RequestParam BigDecimal discountValue,
			@RequestParam String expiryDate,
			@RequestParam(defaultValue = "false") boolean active,
			@RequestParam(defaultValue = "false") boolean appliesToAllTours,
			@RequestParam(required = false) BigDecimal minOrderAmount,
			@RequestParam(required = false) BigDecimal maxDiscountAmount,
			@RequestParam(required = false) Integer maxUsages,
			@RequestParam(required = false) List<Long> tourIds) {
		Promotion promotion = promotionRepository.findById(id).orElse(null);
		Instant expiryInstant = parseExpiry(expiryDate);
		if (promotion == null || discountValue == null || discountValue.signum() <= 0 || expiryInstant == null) {
			return "redirect:/admin/promotions?error=invalid";
		}
		promotion.setDiscountType(discountType);
		promotion.setDiscountValue(discountValue);
		promotion.setExpiryDate(expiryInstant);
		promotion.setActive(active);
		promotion.setAppliesToAllTours(appliesToAllTours);
		promotion.setMinOrderAmount(minOrderAmount);
		promotion.setMaxDiscountAmount(maxDiscountAmount);
		promotion.setMaxUsages(maxUsages);
		promotion.getApplicableTours().clear();
		if (!appliesToAllTours && tourIds != null && !tourIds.isEmpty()) {
			promotion.getApplicableTours().addAll(tourRepository.findAllById(tourIds));
		}
		promotionRepository.save(promotion);
		return "redirect:/admin/promotions?updated=1";
	}

	@PostMapping("/{id}/delete")
	public String delete(@PathVariable Long id) {
		Promotion promotion = promotionRepository.findById(id).orElse(null);
		if (promotion == null) {
			return "redirect:/admin/promotions?error=notfound";
		}
		if (!promotion.getBookings().isEmpty()) {
			return "redirect:/admin/promotions?error=inuse";
		}
		promotionRepository.delete(promotion);
		return "redirect:/admin/promotions?deleted=1";
	}
}
