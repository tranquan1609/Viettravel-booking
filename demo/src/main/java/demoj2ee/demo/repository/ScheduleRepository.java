package demoj2ee.demo.repository;

import demoj2ee.demo.entity.Schedule;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

	List<Schedule> findByTourId(Long tourId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from Schedule s where s.id = :id")
	Optional<Schedule> findByIdForUpdate(@Param("id") Long id);
}
