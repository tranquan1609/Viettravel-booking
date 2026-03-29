package demoj2ee.demo.repository;

import demoj2ee.demo.entity.TicketPassListing;
import demoj2ee.demo.entity.enums.PassListingStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketPassListingRepository extends JpaRepository<TicketPassListing, Long> {

	boolean existsByBooking_IdAndStatus(Long bookingId, PassListingStatus status);

	Optional<TicketPassListing> findByBooking_IdAndStatus(Long bookingId, PassListingStatus status);

	@Query("select l from TicketPassListing l join fetch l.booking b join fetch b.user join fetch b.schedule s join fetch s.tour t where l.status = :st order by l.createdAt desc")
	List<TicketPassListing> findAllListedWithDetails(@Param("st") PassListingStatus st);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select l from TicketPassListing l join fetch l.booking b join fetch b.schedule join fetch l.seller where l.id = :id")
	Optional<TicketPassListing> findByIdForPurchase(@Param("id") Long id);

	@Query("select l from TicketPassListing l join fetch l.booking b join fetch b.schedule s join fetch s.tour t join fetch l.seller where l.id = :id")
	Optional<TicketPassListing> findByIdWithDetails(@Param("id") Long id);
}
