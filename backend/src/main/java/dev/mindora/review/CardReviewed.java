package dev.mindora.review;

import java.time.Instant;
import java.util.UUID;

/**
 * Published when a card is answered, within the transaction that records the answer.
 * @param durationMs how long the answer took, if known
 */
public record CardReviewed(UUID userId, UUID cardId, Instant reviewedAt, Integer durationMs) {
}
