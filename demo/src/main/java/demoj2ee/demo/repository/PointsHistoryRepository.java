package demoj2ee.demo.repository;

import demoj2ee.demo.entity.PointsHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointsHistoryRepository extends JpaRepository<PointsHistory, Long> {

	List<PointsHistory> findByUserIdOrderByCreatedAtDesc(Long userId);
}
