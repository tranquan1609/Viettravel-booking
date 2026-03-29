package demoj2ee.demo.entity;

import demoj2ee.demo.entity.enums.PromotionDiscountType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "promotions")
public class Promotion {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 64)
	private String code;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 24)
	private PromotionDiscountType discountType = PromotionDiscountType.PERCENT;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal discountValue;

	@Column(nullable = false)
	private Instant expiryDate;

	@Column(nullable = false)
	private boolean active = true;

	/** Áp dụng mọi tour; nếu false thì chỉ tour trong {@code applicableTours} */
	@Column(nullable = false)
	private boolean appliesToAllTours = true;

	/** Đơn tối thiểu (theo totalPrice trước giảm), null = không yêu cầu */
	@Column(precision = 12, scale = 2)
	private BigDecimal minOrderAmount;

	/** Trần số tiền giảm khi kiểu PERCENT (null = không giới hạn) */
	@Column(precision = 12, scale = 2)
	private BigDecimal maxDiscountAmount;

	/** Giới hạn số lần dùng toàn hệ thống; null = không giới hạn */
	private Integer maxUsages;

	@Column(nullable = false)
	private int usedCount = 0;

	@ManyToMany
	@JoinTable(
			name = "promotion_tours",
			joinColumns = @JoinColumn(name = "promotion_id"),
			inverseJoinColumns = @JoinColumn(name = "tour_id")
	)
	private Set<Tour> applicableTours = new HashSet<>();

	@OneToMany(mappedBy = "promotion")
	private List<Booking> bookings = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public PromotionDiscountType getDiscountType() {
		return discountType;
	}

	public void setDiscountType(PromotionDiscountType discountType) {
		this.discountType = discountType;
	}

	public BigDecimal getDiscountValue() {
		return discountValue;
	}

	public void setDiscountValue(BigDecimal discountValue) {
		this.discountValue = discountValue;
	}

	public Instant getExpiryDate() {
		return expiryDate;
	}

	public void setExpiryDate(Instant expiryDate) {
		this.expiryDate = expiryDate;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public boolean isAppliesToAllTours() {
		return appliesToAllTours;
	}

	public void setAppliesToAllTours(boolean appliesToAllTours) {
		this.appliesToAllTours = appliesToAllTours;
	}

	public BigDecimal getMinOrderAmount() {
		return minOrderAmount;
	}

	public void setMinOrderAmount(BigDecimal minOrderAmount) {
		this.minOrderAmount = minOrderAmount;
	}

	public BigDecimal getMaxDiscountAmount() {
		return maxDiscountAmount;
	}

	public void setMaxDiscountAmount(BigDecimal maxDiscountAmount) {
		this.maxDiscountAmount = maxDiscountAmount;
	}

	public Integer getMaxUsages() {
		return maxUsages;
	}

	public void setMaxUsages(Integer maxUsages) {
		this.maxUsages = maxUsages;
	}

	public int getUsedCount() {
		return usedCount;
	}

	public void setUsedCount(int usedCount) {
		this.usedCount = usedCount;
	}

	public Set<Tour> getApplicableTours() {
		return applicableTours;
	}

	public List<Booking> getBookings() {
		return bookings;
	}
}
