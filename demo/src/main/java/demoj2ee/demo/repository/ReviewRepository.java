package demoj2ee.demo.repository;

import demoj2ee.demo.entity.Review;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, Long> {

	List<Review> findByTourId(Long tourId);

	Optional<Review> findByUserIdAndTourId(Long userId, Long tourId);

	List<Review> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
