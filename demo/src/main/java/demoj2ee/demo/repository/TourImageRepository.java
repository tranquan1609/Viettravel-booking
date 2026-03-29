package demoj2ee.demo.repository;

import demoj2ee.demo.entity.TourImage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TourImageRepository extends JpaRepository<TourImage, Long> {

	List<TourImage> findByTourIdOrderBySortOrderAsc(Long tourId);
}
