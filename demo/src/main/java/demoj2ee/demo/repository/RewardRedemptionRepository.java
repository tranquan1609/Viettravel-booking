package demoj2ee.demo.repository;

import demoj2ee.demo.entity.RewardRedemption;
import demoj2ee.demo.entity.enums.RedemptionStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RewardRedemptionRepository extends JpaRepository<RewardRedemption, Long> {

	List<RewardRedemption> findByUserIdOrderByCreatedAtDesc(Long userId);

	List<RewardRedemption> findAllByOrderByCreatedAtDesc();

	List<RewardRedemption> findByStatusOrderByCreatedAtDesc(RedemptionStatus status);
}
