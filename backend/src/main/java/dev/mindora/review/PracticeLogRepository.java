package dev.mindora.review;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface PracticeLogRepository extends JpaRepository<PracticeLogEntry, UUID> {

}
