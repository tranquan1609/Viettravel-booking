package demoj2ee.demo.entity;

import demoj2ee.demo.entity.enums.UserRole;
import demoj2ee.demo.entity.enums.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 64)
	private String username;

	@Column(nullable = false, length = 255)
	private String password;

	@Column(nullable = false, unique = true, length = 255)
	private String email;

	@Column(length = 255)
	private String fullName;

	@Column(length = 32)
	private String phone;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 16)
	private UserRole role = UserRole.USER;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 24)
	private UserStatus status = UserStatus.ACTIVE;

	@Column(unique = true, length = 64)
	private String emailVerificationToken;

	/** Ma 6 so gui qua email khi dang ky (luu tam toi khi xac thuc). */
	@Column(length = 16)
	private String emailVerificationCode;

	private Instant emailVerificationExpiresAt;

	@Column(nullable = false)
	private int points = 0;

	/** Số dư ví nội bộ (demo) — dùng khi mua pass trên khu pass vé. */
	@Column(precision = 12, scale = 2)
	private BigDecimal walletBalance = BigDecimal.ZERO;

	@OneToMany(mappedBy = "user")
	private List<Booking> bookings = new ArrayList<>();

	@OneToMany(mappedBy = "user")
	private List<Review> reviews = new ArrayList<>();

	@OneToMany(mappedBy = "user")
	private List<PointsHistory> pointsHistories = new ArrayList<>();

	@OneToMany(mappedBy = "user")
	private List<RewardRedemption> rewardRedemptions = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public UserRole getRole() {
		return role;
	}

	public void setRole(UserRole role) {
		this.role = role;
	}

	public UserStatus getStatus() {
		return status;
	}

	public void setStatus(UserStatus status) {
		this.status = status;
	}

	public String getEmailVerificationToken() {
		return emailVerificationToken;
	}

	public void setEmailVerificationToken(String emailVerificationToken) {
		this.emailVerificationToken = emailVerificationToken;
	}

	public String getEmailVerificationCode() {
		return emailVerificationCode;
	}

	public void setEmailVerificationCode(String emailVerificationCode) {
		this.emailVerificationCode = emailVerificationCode;
	}

	public Instant getEmailVerificationExpiresAt() {
		return emailVerificationExpiresAt;
	}

	public void setEmailVerificationExpiresAt(Instant emailVerificationExpiresAt) {
		this.emailVerificationExpiresAt = emailVerificationExpiresAt;
	}

	public int getPoints() {
		return points;
	}

	public void setPoints(int points) {
		this.points = points;
	}

	public BigDecimal getWalletBalance() {
		return walletBalance;
	}

	public void setWalletBalance(BigDecimal walletBalance) {
		this.walletBalance = walletBalance;
	}

	public List<Booking> getBookings() {
		return bookings;
	}

	public List<Review> getReviews() {
		return reviews;
	}

	public List<PointsHistory> getPointsHistories() {
		return pointsHistories;
	}

	public List<RewardRedemption> getRewardRedemptions() {
		return rewardRedemptions;
	}
}
