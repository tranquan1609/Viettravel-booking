package demoj2ee.demo.dto;

/**
 * Thông tin user tối giản cho thanh điều hướng (không chứa mật khẩu).
 */
public class NavUser {

	private final Long id;
	private final String displayName;
	private final String username;
	private final boolean admin;

	public NavUser(Long id, String displayName, String username, boolean admin) {
		this.id = id;
		this.displayName = displayName;
		this.username = username;
		this.admin = admin;
	}

	public Long getId() {
		return id;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getUsername() {
		return username;
	}

	public boolean isAdmin() {
		return admin;
	}
}
