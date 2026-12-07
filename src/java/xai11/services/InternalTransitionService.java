package xai11.services;

import org.springframework.stereotype.Service;
import xai11.dto.InternalTransitionDto;
import xai11.dto.InternalTransitionRequest;
import xai11.entities.InternalTransition;
import xai11.repositories.InternalTransitionRepository;
import xai11.repositories.PortModeRepository;

@Service
public class InternalTransitionService extends CatalogCrudService<InternalTransition, InternalTransitionRequest, InternalTransitionDto> {

    private final PortModeRepository portModeRepository;

    public InternalTransitionService(
            InternalTransitionRepository repository,
            PortModeRepository portModeRepository
    ) {
        super(repository, "Внутренние переходы");
        this.portModeRepository = portModeRepository;
    }

    @Override
    protected InternalTransition newEntity() {
        return new InternalTransition();
    }

    @Override
    protected void apply(InternalTransition entity, InternalTransitionRequest request) {
        entity.setInputPortMode(requireReference(portModeRepository, request.inputPortModeId(), "inputPortModeId"));
        entity.setOutputPortMode(requireReference(portModeRepository, request.outputPortModeId(), "outputPortModeId"));
    }

    @Override
    protected InternalTransitionDto toDto(InternalTransition entity) {
        return new InternalTransitionDto(
                entity.getId(),
                entity.getInputPortMode().getId(),
                entity.getOutputPortMode().getId()
        );
    }
}
