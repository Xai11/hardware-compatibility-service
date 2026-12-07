package xai11.services;

import org.springframework.stereotype.Service;
import xai11.dto.ComponentDto;
import xai11.dto.ComponentRequest;
import xai11.entities.Component;
import xai11.repositories.ComponentRepository;

@Service
public class ComponentService extends CatalogCrudService<Component, ComponentRequest, ComponentDto> {

    public ComponentService(ComponentRepository repository) {
        super(repository, "Компоненты");
    }

    @Override
    protected Component newEntity() {
        return new Component();
    }

    @Override
    protected void apply(Component entity, ComponentRequest request) {
        entity.setName(request.name());
        entity.setCategory(request.category());
        entity.setCost(request.cost());
    }

    @Override
    protected ComponentDto toDto(Component entity) {
        return new ComponentDto(
                entity.getId(),
                entity.getName(),
                entity.getCategory(),
                entity.getCost()
        );
    }
}
