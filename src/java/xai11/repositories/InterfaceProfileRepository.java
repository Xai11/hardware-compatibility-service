package xai11.repositories;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import xai11.entities.InterfaceProfile;

public interface InterfaceProfileRepository extends JpaRepository<InterfaceProfile, UUID> {
}
