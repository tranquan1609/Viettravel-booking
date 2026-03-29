package demoj2ee.demo.service;

import demoj2ee.demo.entity.Booking;
import demoj2ee.demo.entity.TicketPass;
import demoj2ee.demo.entity.TicketPassListing;
import demoj2ee.demo.entity.User;
import demoj2ee.demo.entity.enums.BookingStatus;
import demoj2ee.demo.entity.enums.PassListingStatus;
import demoj2ee.demo.repository.BookingRepository;
import demoj2ee.demo.repository.TicketPassListingRepository;
import demoj2ee.demo.repository.TicketPassRepository;
import demoj2ee.demo.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PassMarketService {

	public static final BigDecimal MAX_PRICE_RATIO = new BigDecimal("0.70");

	public record QuantityMaxRow(int quantity, BigDecimal maxPrice) {}

	public record ListForSaleResult(String errorCode, Long redirectBookingId) {
		public static ListForSaleResult ok(Long redirectBookingId) {
			return new ListForSaleResult(null, redirectBookingId);
		}

		public static ListForSaleResult err(String code) {
			return new ListForSaleResult(code, null);
		}

		public boolean isOk() {
			return errorCode == null;
		}
	}

	private final BookingRepository bookingRepository;
	private final TicketPassRepository ticketPassRepository;
	private final TicketPassListingRepository ticketPassListingRepository;
	private final UserRepository userRepository;

	public PassMarketService(
			BookingRepository bookingRepository,
			TicketPassRepository ticketPassRepository,
			TicketPassListingRepository ticketPassListingRepository,
			UserRepository userRepository) {
		this.bookingRepository = bookingRepository;
		this.ticketPassRepository = ticketPassRepository;
		this.ticketPassListingRepository = ticketPassListingRepository;
		this.userRepository = userRepository;
	}

	/** 70% × phần finalPrice tương ứng với {@code quantity} chỗ (chia đều theo partySize). */
	public BigDecimal maxPassPrice(Booking booking, int quantity) {
		int n = booking.getPartySize();
		if (quantity < 1 || quantity > n) {
			return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
		}
		BigDecimal portion = booking.getFinalPrice()
				.multiply(BigDecimal.valueOf(quantity))
				.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP);
		return portion.multiply(MAX_PRICE_RATIO).setScale(2, RoundingMode.HALF_UP);
	}

	public BigDecimal maxPassPrice(Booking booking) {
		return maxPassPrice(booking, booking.getPartySize());
	}

	public List<QuantityMaxRow> maxPassPriceRows(Booking booking) {
		List<QuantityMaxRow> rows = new ArrayList<>();
		for (int q = 1; q <= booking.getPartySize(); q++) {
			rows.add(new QuantityMaxRow(q, maxPassPrice(booking, q)));
		}
		return rows;
	}

	private static BigDecimal nz(BigDecimal v) {
		return v != null ? v : BigDecimal.ZERO;
	}

	/**
	 * Tách {@code k} chỗ sang booking mới (giữ tổng tiền/giảm giá khớp đơn gốc), rồi đăng bán booking mới.
	 * Nếu {@code k == partySize} thì không tách.
	 */
	private Booking splitOffPortion(Booking parent, int k, User seller) {
		int n = parent.getPartySize();
		BigDecimal nBd = BigDecimal.valueOf(n);
		BigDecimal kBd = BigDecimal.valueOf(k);

		BigDecimal totalK = parent.getTotalPrice().multiply(kBd).divide(nBd, 2, RoundingMode.HALF_UP);
		BigDecimal totalRem = parent.getTotalPrice().subtract(totalK);

		BigDecimal discK = parent.getDiscountAmount().multiply(kBd).divide(nBd, 2, RoundingMode.HALF_UP);
		BigDecimal discRem = parent.getDiscountAmount().subtract(discK);

		BigDecimal finalK = totalK.subtract(discK);
		BigDecimal finalRem = totalRem.subtract(discRem);

		parent.setPartySize(n - k);
		parent.setTotalPrice(totalRem);
		parent.setDiscountAmount(discRem);
		parent.setFinalPrice(finalRem);
		bookingRepository.save(parent);

		Booking child = new Booking();
		child.setUser(seller);
		child.setSchedule(parent.getSchedule());
		child.setStatus(BookingStatus.CONFIRMED);
		child.setPartySize(k);
		child.setTotalPrice(totalK);
		child.setDiscountAmount(discK);
		child.setFinalPrice(finalK);
		child.setPromotion(parent.getPromotion());
		child.setContactNote("Tach tu don #" + parent.getId());
		bookingRepository.save(child);
		return child;
	}

	private void ensureListingOnBooking(Booking target, User seller, BigDecimal listPrice) {
		TicketPass pass = ticketPassRepository.findByBookingId(target.getId()).orElseGet(() -> {
			TicketPass p = new TicketPass();
			p.setBooking(target);
			p.setOwner(seller);
			p.setPassCode("PASS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
			return ticketPassRepository.save(p);
		});
		pass.setOwner(seller);
		ticketPassRepository.save(pass);

		TicketPassListing listing = new TicketPassListing();
		listing.setBooking(target);
		listing.setSeller(seller);
		listing.setListPrice(listPrice);
		listing.setStatus(PassListingStatus.LISTED);
		ticketPassListingRepository.save(listing);
	}

	@Transactional
	public ListForSaleResult listForSale(Long bookingId, User seller, BigDecimal listPrice, int passQuantity) {
		if (listPrice == null || listPrice.compareTo(BigDecimal.ZERO) <= 0) {
			return ListForSaleResult.err("price");
		}
		listPrice = listPrice.setScale(2, RoundingMode.HALF_UP);

		Booking booking = bookingRepository.findByIdForUpdate(bookingId).orElse(null);
		if (booking == null || !booking.getUser().getId().equals(seller.getId())) {
			return ListForSaleResult.err("owner");
		}
		if (booking.getStatus() != BookingStatus.CONFIRMED) {
			return ListForSaleResult.err("status");
		}
		int n = booking.getPartySize();
		if (passQuantity < 1 || passQuantity > n) {
			return ListForSaleResult.err("qty");
		}
		LocalDate start = booking.getSchedule().getStartDate();
		if (start.isBefore(LocalDate.now())) {
			return ListForSaleResult.err("past");
		}
		if (ticketPassListingRepository.existsByBooking_IdAndStatus(bookingId, PassListingStatus.LISTED)) {
			return ListForSaleResult.err("already");
		}
		if (listPrice.compareTo(maxPassPrice(booking, passQuantity)) > 0) {
			return ListForSaleResult.err("max");
		}

		if (passQuantity == n) {
			ensureListingOnBooking(booking, seller, listPrice);
			return ListForSaleResult.ok(booking.getId());
		}

		Booking listedBooking = splitOffPortion(booking, passQuantity, seller);
		ensureListingOnBooking(listedBooking, seller, listPrice);
		return ListForSaleResult.ok(listedBooking.getId());
	}

	@Transactional
	public Optional<String> cancelListing(Long bookingId, User seller) {
		TicketPassListing listing = ticketPassListingRepository
				.findByBooking_IdAndStatus(bookingId, PassListingStatus.LISTED)
				.orElse(null);
		if (listing == null) {
			return Optional.of("none");
		}
		if (!listing.getSeller().getId().equals(seller.getId())) {
			return Optional.of("owner");
		}
		listing.setStatus(PassListingStatus.CANCELLED);
		ticketPassListingRepository.save(listing);
		return Optional.empty();
	}

	@Transactional
	public Optional<String> purchase(Long listingId, Long buyerId) {
		TicketPassListing listing = ticketPassListingRepository.findByIdForPurchase(listingId).orElse(null);
		if (listing == null) {
			return Optional.of("missing");
		}
		if (listing.getStatus() != PassListingStatus.LISTED) {
			return Optional.of("gone");
		}
		Booking booking = listing.getBooking();
		if (booking.getStatus() != BookingStatus.CONFIRMED) {
			return Optional.of("bookingStatus");
		}
		User seller = listing.getSeller();
		if (seller.getId().equals(buyerId)) {
			return Optional.of("self");
		}
		BigDecimal price = listing.getListPrice();

		User buyer = userRepository.lockById(buyerId).orElse(null);
		User sellerLocked = userRepository.lockById(seller.getId()).orElse(null);
		if (buyer == null || sellerLocked == null) {
			return Optional.of("user");
		}
		BigDecimal buyerBal = nz(buyer.getWalletBalance());
		if (buyerBal.compareTo(price) < 0) {
			return Optional.of("funds");
		}
		buyer.setWalletBalance(buyerBal.subtract(price));
		sellerLocked.setWalletBalance(nz(sellerLocked.getWalletBalance()).add(price));

		booking.setUser(buyer);
		TicketPass pass = ticketPassRepository.findByBookingId(booking.getId()).orElse(null);
		if (pass != null) {
			pass.setOwner(buyer);
			ticketPassRepository.save(pass);
		}

		listing.setStatus(PassListingStatus.SOLD);
		listing.setBuyer(buyer);
		listing.setSoldAt(Instant.now());

		userRepository.save(buyer);
		userRepository.save(sellerLocked);
		bookingRepository.save(booking);
		ticketPassListingRepository.save(listing);
		return Optional.empty();
	}
}
