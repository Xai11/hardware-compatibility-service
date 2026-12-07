package xai11.services;

import org.springframework.stereotype.Service;
import xai11.dto.ConnectionRuleDto;
import xai11.dto.ConnectionRuleRequest;
import xai11.entities.ConnectionRule;
import xai11.repositories.ConnectionRuleRepository;
import xai11.repositories.InterfaceProfileRepository;
import xai11.repositories.SignalModeRepository;

@Service
public class ConnectionRuleService extends CatalogCrudService<ConnectionRule, ConnectionRuleRequest, ConnectionRuleDto> {

    private final InterfaceProfileRepository interfaceProfileRepository;
    private final SignalModeRepository signalModeRepository;

    public ConnectionRuleService(
            ConnectionRuleRepository repository,
            InterfaceProfileRepository interfaceProfileRepository,
            SignalModeRepository signalModeRepository
    ) {
        super(repository, "Правила соединения");
        this.interfaceProfileRepository = interfaceProfileRepository;
        this.signalModeRepository = signalModeRepository;
    }

    @Override
    protected ConnectionRule newEntity() {
        return new ConnectionRule();
    }

    @Override
    protected void apply(ConnectionRule entity, ConnectionRuleRequest request) {
        entity.setSourceProfile(requireReference(interfaceProfileRepository, request.sourceProfileId(), "sourceProfileId"));
        entity.setTargetProfile(requireReference(interfaceProfileRepository, request.targetProfileId(), "targetProfileId"));
        entity.setSignalMode(requireReference(signalModeRepository, request.signalModeId(), "signalModeId"));
    }

    @Override
    protected ConnectionRuleDto toDto(ConnectionRule entity) {
        return new ConnectionRuleDto(
                entity.getId(),
                entity.getSourceProfile().getId(),
                entity.getTargetProfile().getId(),
                entity.getSignalMode().getId()
        );
    }
}
