package demoj2ee.demo.entity.enums;

public enum TourCategory {
	BEACH("🏝️", "Tour bien", "Nghi duong & resort"),
	MOUNTAIN("🏔️", "Tour nui", "Kham pha & trekking"),
	CITY("🌆", "Tour thanh pho", "Van hoa & am thuc"),
	ECO("🌿", "Tour sinh thai", "Thien nhien & trai nghiem xanh"),
	CAMPING("🏕️", "Tour cam trai", "Da ngoai & ngoai troi"),
	CULINARY("🍜", "Tour am thuc", "Kham pha dac san dia phuong"),
	CULTURE("🏛️", "Tour van hoa", "Di san & truyen thong"),
	ENTERTAINMENT("🎢", "Tour giai tri", "Vui choi & trai nghiem"),
	LUXURY_RESORT("💆", "Tour nghi duong cao cap", "Resort & thu gian"),
	ADVENTURE("🧗", "Tour mao hiem", "Thu thach & kham pha"),
	CHECKIN("📸", "Tour check-in", "Song ao & canh dep"),
	FAMILY("👨‍👩‍👧", "Tour gia dinh", "An toan & phu hop moi lua tuoi"),
	COUPLE("💑", "Tour cap doi", "Lang man & rieng tu");

	private final String emoji;
	private final String displayName;
	private final String subtitle;

	TourCategory(String emoji, String displayName, String subtitle) {
		this.emoji = emoji;
		this.displayName = displayName;
		this.subtitle = subtitle;
	}

	public String getEmoji() {
		return emoji;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getSubtitle() {
		return subtitle;
	}
}
