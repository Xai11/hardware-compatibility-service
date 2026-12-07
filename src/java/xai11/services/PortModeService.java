package xai11.services;

import org.springframework.stereotype.Service;
import xai11.dto.PortModeDto;
import xai11.dto.PortModeRequest;
import xai11.entities.PortMode;
import xai11.repositories.PortModeRepository;
import xai11.repositories.PortRepository;
import xai11.repositories.SignalModeRepository;

@Service
public class PortModeService extends CatalogCrudService<PortMode, PortModeRequest, PortModeDto> {

    private final PortRepository portRepository;
    private final SignalModeRepository signalModeRepository;

    public PortModeService(
            PortModeRepository repository,
            PortRepository portRepository,
            SignalModeRepository signalModeRepository
    ) {
        super(repository, "Режимы портов");
        this.portRepository = portRepository;
        this.signalModeRepository = signalModeRepository;
    }

    @Override
    protected PortMode newEntity() {
        return new PortMode();
    }

    @Override
    protected void apply(PortMode entity, PortModeRequest request) {
        entity.setPort(requireReference(portRepository, request.portId(), "portId"));
        entity.setSignalMode(requireReference(signalModeRepository, request.signalModeId(), "signalModeId"));
    }

    @Override
    protected PortModeDto toDto(PortMode entity) {
        return new PortModeDto(
                entity.getId(),
                entity.getPort().getId(),
                entity.getSignalMode().getId()
        );
    }
}
