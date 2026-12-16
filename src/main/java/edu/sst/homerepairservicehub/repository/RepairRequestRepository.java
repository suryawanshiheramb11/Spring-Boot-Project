package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.RepairRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

	/** Find requests by a complete tag, ignoring case; each request is returned once. */
	@Query("select distinct r from RepairRequest r join r.tags t "
			+ "where lower(t) = lower(:tag) order by r.id")
	List<RepairRequest> findDistinctByTag(@Param("tag") String tag);

	/** Find requests by owner. Derived from the {@code owner.id} property path. */
	List<RepairRequest> findByOwner_Id(Long ownerId);
}
