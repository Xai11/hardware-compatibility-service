package xai11.repositories;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import xai11.entities.PortMode;

public interface PortModeRepository extends JpaRepository<PortMode, UUID> {

    List<PortMode> findAllByPort_IdIn(Collection<UUID> portIds);

    @Query("""
            select mode from PortMode mode
            join fetch mode.signalMode
            join fetch mode.port port
            join fetch port.component
            """)
    List<PortMode> findAllForChainSearch();
}
