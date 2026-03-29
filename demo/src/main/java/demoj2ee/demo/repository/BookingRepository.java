package demoj2ee.demo.repository;

import demoj2ee.demo.entity.Booking;
import demoj2ee.demo.entity.enums.BookingStatus;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select b from Booking b join fetch b.schedule where b.id = :id")
	Optional<Booking> findByIdForUpdate(@Param("id") Long id);

	List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

	List<Booking> findByStatusOrderByCreatedAtDesc(BookingStatus status);

	Optional<Booking> findFirstByIdAndStatus(Long id, BookingStatus status);
}
