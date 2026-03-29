package demoj2ee.demo.config;

import demoj2ee.demo.dto.NavUser;
import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.UserRole;
import demoj2ee.demo.entity.enums.UserStatus;
import demoj2ee.demo.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice(basePackages = "demoj2ee.demo.controller.web")
public class GlobalModelAdvice {

	public static final String SESSION_USER_ID = "AUTH_USER_ID";

	private final UserRepository userRepository;

	public GlobalModelAdvice(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@ModelAttribute
	public void addNavUser(HttpSession session, Model model) {
		Object raw = session.getAttribute(SESSION_USER_ID);
		if (!(raw instanceof Long userId)) {
			return;
		}
		User user = userRepository.findById(userId).orElse(null);
		if (user == null || user.getStatus() != UserStatus.ACTIVE) {
			return;
		}
		String display = StringUtils.hasText(user.getFullName()) ? user.getFullName() : user.getUsername();
		boolean admin = user.getRole() == UserRole.ADMIN;
		model.addAttribute("navUser", new NavUser(user.getId(), display, user.getUsername(), admin));
	}
}
