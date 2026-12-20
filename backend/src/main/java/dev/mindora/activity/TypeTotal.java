package dev.mindora.activity;

/** How many events of a type happened in a period, and their total duration. */
record TypeTotal(ActivityType type, Long count, Long durationMs) {
}
