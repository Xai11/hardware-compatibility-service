package xai11.repositories;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import xai11.entities.InternalTransition;

public interface InternalTransitionRepository extends JpaRepository<InternalTransition, UUID> {
}
