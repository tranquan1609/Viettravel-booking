package demoj2ee.demo.repository;

import demoj2ee.demo.entity.Gift;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GiftRepository extends JpaRepository<Gift, Long> {

	List<Gift> findByActiveTrue();
}
