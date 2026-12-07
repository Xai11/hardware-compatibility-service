package xai11.repositories;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import xai11.entities.SignalMode;

public interface SignalModeRepository extends JpaRepository<SignalMode, UUID> {
}
