package dev.mindora.progress;

import java.time.Instant;
import java.util.UUID;

/** Published when a lesson is marked as done, once: marking it again publishes nothing. */
public record LessonCompleted(UUID userId, UUID lessonId, Instant completedAt) {
}
