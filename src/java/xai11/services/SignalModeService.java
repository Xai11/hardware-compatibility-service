package xai11.services;

import org.springframework.stereotype.Service;
import xai11.dto.SignalModeDto;
import xai11.dto.SignalModeRequest;
import xai11.entities.SignalMode;
import xai11.repositories.SignalModeRepository;

@Service
public class SignalModeService extends CatalogCrudService<SignalMode, SignalModeRequest, SignalModeDto> {

    public SignalModeService(SignalModeRepository repository) {
        super(repository, "Режимы сигнала");
    }

    @Override
    protected SignalMode newEntity() {
        return new SignalMode();
    }

    @Override
    protected void apply(SignalMode entity, SignalModeRequest request) {
        entity.setCode(request.code());
        entity.setDescription(request.description());
    }

    @Override
    protected SignalModeDto toDto(SignalMode entity) {
        return new SignalModeDto(
                entity.getId(),
                entity.getCode(),
                entity.getDescription()
        );
    }
}
