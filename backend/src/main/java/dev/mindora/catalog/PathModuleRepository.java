package dev.mindora.catalog;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface PathModuleRepository extends JpaRepository<PathModule, UUID> {

	List<PathModule> findByPathIdOrderByPositionAsc(UUID pathId);

	/** Deletes the modules of a path immediately; their items are removed by the database cascade. */
	@Modifying(flushAutomatically = true) // No clear: it would detach the entities the import is still updating.
	@Query("delete from PathModule m where m.pathId = :pathId")
	void deleteByPathId(UUID pathId);

}
