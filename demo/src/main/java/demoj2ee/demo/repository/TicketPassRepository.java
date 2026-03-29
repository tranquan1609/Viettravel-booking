package demoj2ee.demo.repository;

import demoj2ee.demo.entity.TicketPass;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketPassRepository extends JpaRepository<TicketPass, Long> {

	Optional<TicketPass> findByBookingId(Long bookingId);

	Optional<TicketPass> findByPassCode(String passCode);
}
