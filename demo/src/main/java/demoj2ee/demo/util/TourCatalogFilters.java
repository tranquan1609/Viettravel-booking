package demoj2ee.demo.util;

import demoj2ee.demo.entity.Schedule;
import demoj2ee.demo.entity.Tour;
import demoj2ee.demo.entity.enums.TourCategory;
import demoj2ee.demo.entity.enums.TourScope;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.Locale;

public final class TourCatalogFilters {

	private TourCatalogFilters() {
	}

	public static boolean isInternationalTour(Tour t) {
		if (t.getScope() != null) {
			return t.getScope() == TourScope.INTERNATIONAL;
		}
		String hay = normalize(
				(t.getName() != null ? t.getName() : "")
						+ " "
						+ (t.getLocation() != null && t.getLocation().getName() != null ? t.getLocation().getName() : ""));
		String[] keys = {
				"thai lan", "thailand", "bangkok", "phuket",
				"nhat ban", "japan", "tokyo", "osaka", "kyoto",
				"han quoc", "korea", "seoul", "busan",
				"singapore", "malaysia", "kuala", "bali", "indonesia",
				"phap", "france", "paris",
				"uc ", "australia", "sydney", "melbourne",
				"my ", "usa", "america", "new york",
				"europe", "chau au", "dubai", "uae",
				"trung quoc", "china", "beijing", "shanghai",
				"anh ", "uk ", "london",
				"campuchia", "cambodia", "lao ", "philippines", "taiwan"
		};
		for (String k : keys) {
			if (hay.contains(k)) {
				return true;
			}
		}
		return false;
	}

	public static boolean matchesScope(Tour t, String scope) {
		if (scope == null || scope.isBlank()) {
			return true;
		}
		boolean intl = isInternationalTour(t);
		if ("international".equalsIgnoreCase(scope.trim())) {
			return intl;
		}
		if ("domestic".equalsIgnoreCase(scope.trim())) {
			return !intl;
		}
		return true;
	}

	public static boolean matchesCategory(Tour t, TourCategory category) {
		if (category == null) {
			return true;
		}
		return t.getCategories() != null && t.getCategories().contains(category);
	}

	public static boolean matchesDepartDate(Tour t, LocalDate departDate, Integer minPartySize) {
		if (departDate == null && (minPartySize == null || minPartySize < 1)) {
			return true;
		}
		if (t.getSchedules() == null || t.getSchedules().isEmpty()) {
			return false;
		}
		int need = minPartySize != null && minPartySize > 0 ? minPartySize : 1;
		for (Schedule s : t.getSchedules()) {
			if (s == null || s.getStartDate() == null || s.getEndDate() == null) {
				continue;
			}
			if (departDate != null && (departDate.isBefore(s.getStartDate()) || departDate.isAfter(s.getEndDate()))) {
				continue;
			}
			if (s.getSlots() >= need) {
				return true;
			}
		}
		return false;
	}

	private static String normalize(String s) {
		if (s == null) {
			return "";
		}
		String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
		return n.toLowerCase(Locale.ROOT);
	}
}
