package xai11.services;

import org.springframework.stereotype.Service;
import xai11.dto.PortDto;
import xai11.dto.PortRequest;
import xai11.entities.Port;
import xai11.repositories.ComponentRepository;
import xai11.repositories.InterfaceProfileRepository;
import xai11.repositories.PortRepository;

@Service
public class PortService extends CatalogCrudService<Port, PortRequest, PortDto> {

    private final ComponentRepository componentRepository;
    private final InterfaceProfileRepository interfaceProfileRepository;

    public PortService(
            PortRepository repository,
            ComponentRepository componentRepository,
            InterfaceProfileRepository interfaceProfileRepository
    ) {
        super(repository, "Порты");
        this.componentRepository = componentRepository;
        this.interfaceProfileRepository = interfaceProfileRepository;
    }

    @Override
    protected Port newEntity() {
        return new Port();
    }

    @Override
    protected void apply(Port entity, PortRequest request) {
        entity.setComponent(requireReference(componentRepository, request.componentId(), "componentId"));
        entity.setInterfaceProfile(requireReference(interfaceProfileRepository, request.interfaceProfileId(), "interfaceProfileId"));
        entity.setLabel(request.label());
        entity.setDirection(request.direction());
    }

    @Override
    protected PortDto toDto(Port entity) {
        return new PortDto(
                entity.getId(),
                entity.getComponent().getId(),
                entity.getInterfaceProfile().getId(),
                entity.getLabel(),
                entity.getDirection()
        );
    }
}
