package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.User;
import demoj2ee.demo.repository.PointsHistoryRepository;
import demoj2ee.demo.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * TV2 — Hồ sơ & đổi mật khẩu (view test; logic lưu DB sau).
 */
@Controller
@RequestMapping("/me")
public class UserProfileWebController {

	private static final String SESSION_USER_ID = "AUTH_USER_ID";
	private final UserRepository userRepository;
	private final PointsHistoryRepository pointsHistoryRepository;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public UserProfileWebController(UserRepository userRepository, PointsHistoryRepository pointsHistoryRepository) {
		this.userRepository = userRepository;
		this.pointsHistoryRepository = pointsHistoryRepository;
	}

	private User currentUser(HttpSession session) {
		Object userId = session.getAttribute(SESSION_USER_ID);
		if (!(userId instanceof Long id)) {
			return null;
		}
		return userRepository.findById(id).orElse(null);
	}

	@GetMapping("/profile")
	public String profile(Model model, HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		model.addAttribute("me", user);
		model.addAttribute("pointsHistories", pointsHistoryRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream().limit(5).toList());
		model.addAttribute("pageTitle", "Hồ sơ");
		return "user/profile";
	}

	@PostMapping("/profile")
	public String profileSave(
			@RequestParam(required = false) String fullName,
			@RequestParam(required = false) String phone,
			@RequestParam String email,
			HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		if (!user.getEmail().equalsIgnoreCase(email.trim()) && userRepository.existsByEmail(email.trim())) {
			return "redirect:/me/profile?error=email";
		}
		user.setFullName(StringUtils.hasText(fullName) ? fullName.trim() : null);
		user.setPhone(StringUtils.hasText(phone) ? phone.trim() : null);
		user.setEmail(email.trim());
		userRepository.save(user);
		return "redirect:/me/profile?saved=1";
	}

	@GetMapping("/password")
	public String passwordForm(Model model, HttpSession session) {
		if (currentUser(session) == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		model.addAttribute("pageTitle", "Đổi mật khẩu");
		return "user/password";
	}

	@PostMapping("/password")
	public String passwordSave(
			@RequestParam String current,
			@RequestParam String next,
			HttpSession session) {
		User user = currentUser(session);
		if (user == null) {
			return "redirect:/auth/login?needLogin=1";
		}
		if (!passwordEncoder.matches(current, user.getPassword())) {
			return "redirect:/me/password?error=current";
		}
		if (next == null || next.length() < 6) {
			return "redirect:/me/password?error=weak";
		}
		user.setPassword(passwordEncoder.encode(next));
		userRepository.save(user);
		return "redirect:/me/password?saved=1";
	}
}
