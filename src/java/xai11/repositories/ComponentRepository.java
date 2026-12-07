package xai11.repositories;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import xai11.entities.Component;

public interface ComponentRepository extends JpaRepository<Component, UUID> {
}
