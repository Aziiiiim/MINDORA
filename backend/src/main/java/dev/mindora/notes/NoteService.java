package dev.mindora.notes;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;

import dev.mindora.catalog.DomainCatalog;
import dev.mindora.catalog.DomainCatalog.DomainRef;
import dev.mindora.catalog.LessonCatalog;
import dev.mindora.catalog.LessonCatalog.LessonRef;
import dev.mindora.identity.CurrentUser;

/**
 * The learner's notes. New notes must point to a domain and lesson still in the content; existing
 * notes stay readable when their domain or lesson is archived, since they are the learner's own text.
 */
@Service
class NoteService {

	private final NoteRepository notes;

	private final DomainCatalog domains;

	private final LessonCatalog lessons;

	private final CurrentUser currentUser;

	private final Clock clock;

	NoteService(NoteRepository notes, DomainCatalog domains, LessonCatalog lessons, CurrentUser currentUser,
			Clock clock) {
		this.notes = notes;
		this.domains = domains;
		this.lessons = lessons;
		this.currentUser = currentUser;
		this.clock = clock;
	}

	/**
	 * Notes, most recently changed first: all of them, a domain's (including its lessons' notes), or a
	 * lesson's.
	 */
	@Transactional(readOnly = true)
	List<NoteView> list(String domainSlug, String lessonId) {
		UUID userId = currentUser.id();
		List<Note> found;
		if (domainSlug == null) {
			found = notes.findByUserIdOrderByUpdatedAtDesc(userId);
		}
		else if (lessonId == null) {
			found = notes.findByUserIdAndDomainIdOrderByUpdatedAtDesc(userId, domains.getDomain(domainSlug).id());
		}
		else {
			found = notes.findByUserIdAndLessonIdOrderByUpdatedAtDesc(userId,
					lessons.getLesson(domainSlug, lessonId).id());
		}
		return views(found);
	}

	@Transactional
	NoteView create(String domainSlug, String lessonId, String body) {
		DomainRef domain = domains.getDomain(domainSlug);
		UUID lesson = (lessonId != null) ? lessons.getLesson(domainSlug, lessonId).id() : null;
		Note note = notes.save(new Note(currentUser.id(), domain.id(), lesson, body, Instant.now(clock)));
		return views(List.of(note)).get(0);
	}

	@Transactional
	NoteView edit(UUID id, String body) {
		Note note = notes.findByIdAndUserId(id, currentUser.id())
			.orElseThrow(() -> new ErrorResponseException(HttpStatus.NOT_FOUND,
					ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "No note with id '%s'.".formatted(id)),
					null));
		note.edit(body, Instant.now(clock));
		return views(List.of(note)).get(0);
	}

	/** Idempotent: deleting a note that is already gone changes nothing. */
	@Transactional
	void delete(UUID id) {
		notes.findByIdAndUserId(id, currentUser.id()).ifPresent(notes::delete);
	}

	/** Adds the names of domains and lessons, with two queries whatever the number of notes. */
	private List<NoteView> views(List<Note> found) {
		Map<UUID, DomainRef> domainsById = domains.findAllById(found.stream().map(Note::getDomainId).distinct().toList());
		Map<UUID, LessonRef> lessonsById = lessons
			.findAllById(found.stream().map(Note::getLessonId).filter(Objects::nonNull).distinct().toList());
		return found.stream().map(note -> {
			DomainRef domain = domainsById.get(note.getDomainId());
			LessonRef lesson = (note.getLessonId() != null) ? lessonsById.get(note.getLessonId()) : null;
			return new NoteView(note.getId(), note.getBody(), domain, lesson, note.getCreatedAt(), note.getUpdatedAt());
		}).toList();
	}

	/** @param lesson null for a note on the domain itself */
	record NoteView(UUID id, String body, DomainRef domain, LessonRef lesson, Instant createdAt, Instant updatedAt) {
	}

}
