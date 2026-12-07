package xai11.repositories;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import xai11.entities.Port;

public interface PortRepository extends JpaRepository<Port, UUID> {

    List<Port> findAllByComponent_IdIn(Collection<UUID> componentIds);
}
