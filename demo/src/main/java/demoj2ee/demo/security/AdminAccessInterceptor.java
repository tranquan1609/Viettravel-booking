package demoj2ee.demo.security;

import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.UserRole;
import demoj2ee.demo.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AdminAccessInterceptor implements HandlerInterceptor {

	private static final String SESSION_USER_ID = "AUTH_USER_ID";
	private final UserRepository userRepository;

	public AdminAccessInterceptor(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
		HttpSession session = request.getSession(false);
		if (session == null) {
			response.sendRedirect("/auth/login?needLogin=1");
			return false;
		}
		Object userId = session.getAttribute(SESSION_USER_ID);
		if (!(userId instanceof Long id)) {
			response.sendRedirect("/auth/login?needLogin=1");
			return false;
		}
		User user = userRepository.findById(id).orElse(null);
		if (user == null || user.getRole() != UserRole.ADMIN) {
			response.sendRedirect("/?forbidden=admin");
			return false;
		}
		return true;
	}
}
