package demoj2ee.demo.repository;

import demoj2ee.demo.entity.Promotion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {

	Optional<Promotion> findByCodeIgnoreCase(String code);
}
