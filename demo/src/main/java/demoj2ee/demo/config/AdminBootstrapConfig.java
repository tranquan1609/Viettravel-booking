package demoj2ee.demo.config;

import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.UserRole;
import demoj2ee.demo.entity.enums.UserStatus;
import demoj2ee.demo.repository.UserRepository;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class AdminBootstrapConfig {

	private static final BigDecimal DEFAULT_WALLET = new BigDecimal("50000000");

	@Bean
	CommandLineRunner ensureAdminUser(UserRepository userRepository) {
		return args -> {
			String adminUsername = "admin";
			if (userRepository.existsByUsername(adminUsername)) {
				return;
			}
			BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
			User admin = new User();
			admin.setUsername(adminUsername);
			admin.setEmail("admin@local");
			admin.setPassword(encoder.encode("admin123"));
			admin.setRole(UserRole.ADMIN);
			admin.setStatus(UserStatus.ACTIVE);
			admin.setEmailVerificationToken(null);
			admin.setEmailVerificationCode(null);
			admin.setEmailVerificationExpiresAt(null);
			admin.setWalletBalance(DEFAULT_WALLET);
			userRepository.save(admin);
		};
	}

	@Bean
	CommandLineRunner fillNullWallets(UserRepository userRepository) {
		return args -> userRepository.findAll().stream()
				.filter(u -> u.getWalletBalance() == null)
				.forEach(u -> {
					u.setWalletBalance(DEFAULT_WALLET);
					userRepository.save(u);
				});
	}
}
