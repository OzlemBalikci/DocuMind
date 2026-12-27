package com.documind.user.domain.repository;

import com.documind.user.domain.entity.OutboxEvent;
import com.documind.user.domain.enums.OutboxEventType;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxRepository extends JpaRepository<OutboxEvent, UUID> {

	@Query("""
			select count(e) > 0 from OutboxEvent e
			 where e.aggregateId = :aggregateId
			   and e.eventType = :eventType
			   and e.status <> com.documind.user.domain.enums.OutboxStatus.PROCESSED
			""")
	boolean existsPendingDeletion(@Param("aggregateId") UUID aggregateId, @Param("eventType") OutboxEventType eventType);

	Optional<OutboxEvent> findByAggregateIdAndEventType(UUID aggregateId, OutboxEventType eventType);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
	@Query("""
			select e from OutboxEvent e
			 where e.status in (com.documind.user.domain.enums.OutboxStatus.PENDING,
			                    com.documind.user.domain.enums.OutboxStatus.FAILED)
			   and e.availableAt <= :now
			 order by e.createdAt
			""")
	List<OutboxEvent> findDue(@Param("now") Instant now, Pageable page);

	@Query("""
			select e from OutboxEvent e
			 where e.status = com.documind.user.domain.enums.OutboxStatus.PROCESSING
			   and e.availableAt <= :stuckBefore
			""")
	List<OutboxEvent> findStuckProcessing(@Param("stuckBefore") Instant stuckBefore);
}
