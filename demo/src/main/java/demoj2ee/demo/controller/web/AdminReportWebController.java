package demoj2ee.demo.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/reports")
public class AdminReportWebController {

	@GetMapping
	public String dashboard() {
		return "redirect:/admin#du-lieu-chi-tiet";
	}
}
