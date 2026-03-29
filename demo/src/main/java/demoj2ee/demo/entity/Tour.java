package demoj2ee.demo.entity;

import demoj2ee.demo.entity.enums.TourScope;
import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Entity;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import demoj2ee.demo.entity.enums.TourCategory;

@Entity
@Table(name = "tours")
public class Tour {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 255)
	private String name;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal price;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "location_id", nullable = false)
	private Location location;

	@Column(length = 1024)
	private String coverImage;

	@Column(length = 1024)
	private String model3dUrl;

	@Column(length = 1024)
	private String model3dPoster;

	/** Số ngày đi (gợi ý hiển thị; có thể null nếu chỉ dùng schedule) */
	private Integer durationDays;

	@Column(nullable = false)
	private boolean active = true;

	@Enumerated(EnumType.STRING)
	@Column(length = 20)
	private TourScope scope = TourScope.DOMESTIC;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "tour_categories", joinColumns = @JoinColumn(name = "tour_id"))
	@Column(name = "category", length = 40, nullable = false)
	@Enumerated(EnumType.STRING)
	private Set<TourCategory> categories = new LinkedHashSet<>();

	@OneToMany(mappedBy = "tour")
	private List<Schedule> schedules = new ArrayList<>();

	@OneToMany(mappedBy = "tour")
	private List<Review> reviews = new ArrayList<>();

	@OneToMany(mappedBy = "tour")
	private List<TourImage> gallery = new ArrayList<>();

	@OneToMany(mappedBy = "tour")
	private List<ItineraryDay> itineraryDays = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public Location getLocation() {
		return location;
	}

	public void setLocation(Location location) {
		this.location = location;
	}

	public String getCoverImage() {
		return coverImage;
	}

	public void setCoverImage(String coverImage) {
		this.coverImage = coverImage;
	}

	public String getModel3dUrl() {
		return model3dUrl;
	}

	public void setModel3dUrl(String model3dUrl) {
		this.model3dUrl = model3dUrl;
	}

	public String getModel3dPoster() {
		return model3dPoster;
	}

	public void setModel3dPoster(String model3dPoster) {
		this.model3dPoster = model3dPoster;
	}

	public Integer getDurationDays() {
		return durationDays;
	}

	public void setDurationDays(Integer durationDays) {
		this.durationDays = durationDays;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public TourScope getScope() {
		return scope;
	}

	public void setScope(TourScope scope) {
		this.scope = scope;
	}

	public Set<TourCategory> getCategories() {
		return categories;
	}

	public void setCategories(Set<TourCategory> categories) {
		this.categories = categories;
	}

	public List<Schedule> getSchedules() {
		return schedules;
	}

	public List<Review> getReviews() {
		return reviews;
	}

	public List<TourImage> getGallery() {
		return gallery;
	}

	public List<ItineraryDay> getItineraryDays() {
		return itineraryDays;
	}
}
