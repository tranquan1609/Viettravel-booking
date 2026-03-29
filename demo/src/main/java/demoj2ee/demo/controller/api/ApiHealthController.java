package demoj2ee.demo.controller.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Giữ tạm cho kiểm tra server; giai đoạn REST đầy đủ sẽ mở rộng dưới package {@code controller.api}.
 */
@RestController
@RequestMapping("/api")
public class ApiHealthController {

	@GetMapping("/health")
	public Map<String, String> health() {
		return Map.of("status", "ok");
	}
}
