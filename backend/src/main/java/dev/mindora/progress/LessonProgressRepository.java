package dev.mindora.progress;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface LessonProgressRepository extends JpaRepository<LessonProgress, UUID> {

	List<LessonProgress> findByUserIdAndLessonIdIn(UUID userId, Collection<UUID> lessonIds);

	/**
	 * Marks a lesson as done. Idempotent and safe under concurrent requests: the unique constraint
	 * absorbs duplicates, and the first completion date is kept.
	 * @return 1 if the lesson was not done yet, 0 otherwise
	 */
	@Modifying
	@Query(nativeQuery = true, value = """
			insert into lesson_progress (id, user_id, lesson_id, completed_at)
			values (:id, :userId, :lessonId, :completedAt)
			on conflict (user_id, lesson_id) do nothing
			""")
	int markDone(UUID id, UUID userId, UUID lessonId, Instant completedAt);

	@Modifying
	@Query("delete from LessonProgress p where p.userId = :userId and p.lessonId = :lessonId")
	void markNotDone(UUID userId, UUID lessonId);

}
