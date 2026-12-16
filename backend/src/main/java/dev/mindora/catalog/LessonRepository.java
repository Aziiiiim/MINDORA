package dev.mindora.catalog;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface LessonRepository extends JpaRepository<Lesson, UUID> {

	List<Lesson> findByDomainId(UUID domainId);

}
