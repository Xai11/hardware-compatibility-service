package xai11.services;

import org.springframework.stereotype.Service;
import xai11.dto.InterfaceProfileDto;
import xai11.dto.InterfaceProfileRequest;
import xai11.entities.InterfaceProfile;
import xai11.repositories.InterfaceProfileRepository;

@Service
public class InterfaceProfileService extends CatalogCrudService<InterfaceProfile, InterfaceProfileRequest, InterfaceProfileDto> {

    public InterfaceProfileService(InterfaceProfileRepository repository) {
        super(repository, "Профили интерфейсов");
    }

    @Override
    protected InterfaceProfile newEntity() {
        return new InterfaceProfile();
    }

    @Override
    protected void apply(InterfaceProfile entity, InterfaceProfileRequest request) {
        entity.setConnector(request.connector());
        entity.setStandard(request.standard());
        entity.setVersion(request.version());
    }

    @Override
    protected InterfaceProfileDto toDto(InterfaceProfile entity) {
        return new InterfaceProfileDto(
                entity.getId(),
                entity.getConnector(),
                entity.getStandard(),
                entity.getVersion()
        );
    }
}
