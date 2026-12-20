package dev.mindora.activity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ActivityEventRepository extends JpaRepository<ActivityEvent, UUID> {

	/** Per type, how many events happened in {@code [from, to]} and how long they took in total. */
	@Query("""
			select new dev.mindora.activity.TypeTotal(e.type, count(e), coalesce(sum(e.durationMs), 0L))
			from ActivityEvent e
			where e.userId = :userId and e.occurredAt >= :from and e.occurredAt <= :to
			group by e.type
			""")
	List<TypeTotal> totalsByType(UUID userId, Instant from, Instant to);

}
