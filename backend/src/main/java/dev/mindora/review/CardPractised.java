package dev.mindora.review;

import java.time.Instant;
import java.util.UUID;

/**
 * Published when a card is answered in free practice, within the transaction that records it.
 * @param durationMs how long the answer took, if known
 */
public record CardPractised(UUID userId, UUID cardId, Instant practisedAt, Integer durationMs) {
}
