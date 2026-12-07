package xai11.repositories;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import xai11.entities.ConnectionRule;

public interface ConnectionRuleRepository extends JpaRepository<ConnectionRule, UUID> {

    @EntityGraph(attributePaths = "signalMode")
    List<ConnectionRule> findAllBySourceProfile_IdInAndTargetProfile_IdIn(
            Collection<UUID> sourceProfileIds, Collection<UUID> targetProfileIds
    );
}
