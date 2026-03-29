package demoj2ee.demo.repository;

import demoj2ee.demo.entity.ItineraryDay;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItineraryDayRepository extends JpaRepository<ItineraryDay, Long> {

	List<ItineraryDay> findByTourIdOrderByDayNumberAsc(Long tourId);
}
