package demoj2ee.demo.repository;

import demoj2ee.demo.entity.LocationImage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationImageRepository extends JpaRepository<LocationImage, Long> {

	List<LocationImage> findByLocationIdOrderBySortOrderAsc(Long locationId);
}
