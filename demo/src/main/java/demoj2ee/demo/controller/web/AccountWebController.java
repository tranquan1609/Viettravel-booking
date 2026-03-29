package demoj2ee.demo.controller.web;

import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.UserStatus;
import demoj2ee.demo.repository.UserRepository;
import demoj2ee.demo.service.MailNotificationService;
import jakarta.servlet.http.HttpSession;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * Dang ky hai buoc: gui ma 6 so qua email, nhap ma tren form moi kich hoat tai khoan.
 */
@Controller
@RequestMapping("/auth")
public class AccountWebController {

	private static final String SESSION_USER_ID = "AUTH_USER_ID";
	private static final int EMAIL_CODE_VALID_MINUTES = 30;
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private final UserRepository userRepository;
	private final MailNotificationService mailNotificationService;
	private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	public AccountWebController(UserRepository userRepository, MailNotificationService mailNotificationService) {
		this.userRepository = userRepository;
		this.mailNotificationService = mailNotificationService;
	}

	private static String generateSixDigitCode() {
		return String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
	}

	private void issueEmailVerificationCode(User user) {
		user.setEmailVerificationCode(generateSixDigitCode());
		user.setEmailVerificationExpiresAt(Instant.now().plus(EMAIL_CODE_VALID_MINUTES, ChronoUnit.MINUTES));
		user.setEmailVerificationToken(null);
	}

	private static boolean codesEqual(String expected, String provided) {
		if (expected == null || provided == null) {
			return false;
		}
		byte[] a = expected.trim().getBytes(StandardCharsets.UTF_8);
		byte[] b = provided.trim().getBytes(StandardCharsets.UTF_8);
		if (a.length != b.length) {
			return false;
		}
		return MessageDigest.isEqual(a, b);
	}

	@GetMapping("/register")
	public String registerForm(Model model) {
		model.addAttribute("pageTitle", "Đăng ký");
		return "auth/register";
	}

	@PostMapping("/register")
	public String registerSubmit(
			@RequestParam String username,
			@RequestParam String email,
			@RequestParam String password,
			RedirectAttributes redirectAttributes) {
		if (!StringUtils.hasText(username) || !StringUtils.hasText(email) || !StringUtils.hasText(password)) {
			return "redirect:/auth/register?error=missing";
		}
		if (userRepository.existsByUsername(username.trim())) {
			return "redirect:/auth/register?error=username";
		}
		if (userRepository.existsByEmail(email.trim())) {
			return "redirect:/auth/register?error=email";
		}
		User user = new User();
		user.setUsername(username.trim());
		user.setEmail(email.trim());
		user.setPassword(passwordEncoder.encode(password));
		user.setWalletBalance(new BigDecimal("50000000"));
		user.setStatus(UserStatus.PENDING_VERIFICATION);
		issueEmailVerificationCode(user);
		user = userRepository.save(user);
		mailNotificationService.sendRegistrationVerificationCode(user.getEmail(), user.getUsername(), user.getEmailVerificationCode());
		redirectAttributes.addFlashAttribute("pendingEmail", user.getEmail());
		return "redirect:/auth/register/confirm";
	}

	@GetMapping("/register/confirm")
	public String registerConfirmForm(Model model, @RequestParam(required = false) String email) {
		Object flash = model.asMap().get("pendingEmail");
		if (flash instanceof String s && StringUtils.hasText(s)) {
			model.addAttribute("pendingEmail", s);
		} else if (StringUtils.hasText(email)) {
			model.addAttribute("pendingEmail", email);
		} else {
			model.addAttribute("pendingEmail", "");
		}
		model.addAttribute("pageTitle", "Xac thuc email");
		return "auth/register-confirm";
	}

	@PostMapping("/register/confirm")
	public String registerConfirmSubmit(@RequestParam String email, @RequestParam String code) {
		if (!StringUtils.hasText(email) || !StringUtils.hasText(code)) {
			return "redirect:/auth/register/confirm?error=missing";
		}
		User user = userRepository.findByEmailIgnoreCase(email.trim()).orElse(null);
		if (user == null || user.getStatus() != UserStatus.PENDING_VERIFICATION) {
			return "redirect:/auth/register/confirm?error=notpending";
		}
		if (user.getEmailVerificationExpiresAt() != null && Instant.now().isAfter(user.getEmailVerificationExpiresAt())) {
			return "redirect:/auth/register/confirm?error=expired&email=" + urlEncode(email.trim());
		}
		if (!codesEqual(user.getEmailVerificationCode(), code)) {
			return "redirect:/auth/register/confirm?error=badcode&email=" + urlEncode(email.trim());
		}
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerificationCode(null);
		user.setEmailVerificationToken(null);
		user.setEmailVerificationExpiresAt(null);
		userRepository.save(user);
		return "redirect:/auth/login?registered=1";
	}

	private static String urlEncode(String s) {
		return java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
	}

	@GetMapping("/resend-verification")
	public String resendForm(Model model) {
		model.addAttribute("pageTitle", "Gui lai ma xac thuc");
		return "auth/resend-verification";
	}

	@PostMapping("/resend-verification")
	public String resendSubmit(@RequestParam String email, RedirectAttributes redirectAttributes) {
		if (!StringUtils.hasText(email)) {
			return "redirect:/auth/resend-verification?error=missing";
		}
		User user = userRepository.findByEmailIgnoreCase(email.trim()).orElse(null);
		if (user == null || user.getStatus() != UserStatus.PENDING_VERIFICATION) {
			return "redirect:/auth/resend-verification?sent=1";
		}
		issueEmailVerificationCode(user);
		userRepository.save(user);
		mailNotificationService.sendRegistrationVerificationCode(user.getEmail(), user.getUsername(), user.getEmailVerificationCode());
		redirectAttributes.addFlashAttribute("pendingEmail", user.getEmail());
		return "redirect:/auth/register/confirm?resent=1";
	}

	@GetMapping("/login")
	public String loginForm(Model model) {
		model.addAttribute("pageTitle", "Đăng nhập");
		return "auth/login";
	}

	@PostMapping("/login")
	public String loginSubmit(
			@RequestParam String username,
			@RequestParam String password,
			HttpSession session) {
		if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
			return "redirect:/auth/login?error=1";
		}
		User user = userRepository.findByUsername(username.trim()).orElse(null);
		if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
			return "redirect:/auth/login?error=1";
		}
		if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
			return "redirect:/auth/login?error=unverified";
		}
		if (user.getStatus() != UserStatus.ACTIVE) {
			return "redirect:/auth/login?error=locked";
		}
		session.setAttribute(SESSION_USER_ID, user.getId());
		return "redirect:/me/profile?demo=1";
	}

	@GetMapping("/logout")
	public String logout(HttpSession session) {
		session.removeAttribute(SESSION_USER_ID);
		return "redirect:/auth/login?logout=1";
	}
}
