package dev.mindora.notes;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface NoteRepository extends JpaRepository<Note, UUID> {

	List<Note> findByUserIdOrderByUpdatedAtDesc(UUID userId);

	List<Note> findByUserIdAndDomainIdOrderByUpdatedAtDesc(UUID userId, UUID domainId);

	List<Note> findByUserIdAndLessonIdOrderByUpdatedAtDesc(UUID userId, UUID lessonId);

	Optional<Note> findByIdAndUserId(UUID id, UUID userId);

}
