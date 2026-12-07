package xai11.services;

import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import xai11.dto.PageResponse;
import xai11.exceptions.CatalogRecordNotFoundException;
import xai11.exceptions.CatalogReferenceNotFoundException;

public abstract class CatalogCrudService<Entity, Request, Response> {

    private final JpaRepository<Entity, UUID> repository;
    private final String resourceName;

    protected CatalogCrudService(JpaRepository<Entity, UUID> repository, String resourceName) {
        this.repository = repository;
        this.resourceName = resourceName;
    }

    @Transactional(readOnly = true)
    public PageResponse<Response> list(int page, int size) {
        var request = PageRequest.of(page, size, Sort.by("id"));
        return PageResponse.from(repository.findAll(request).map(this::toDto));
    }

    @Transactional(readOnly = true)
    public Response get(UUID id) {
        return toDto(find(id));
    }

    @Transactional
    public Response create(Request request) {
        Entity entity = newEntity();
        apply(entity, request);
        return toDto(repository.saveAndFlush(entity));
    }

    @Transactional
    public Response update(UUID id, Request request) {
        Entity entity = find(id);
        apply(entity, request);
        repository.flush();
        return toDto(entity);
    }

    @Transactional
    public void delete(UUID id) {
        repository.delete(find(id));
        repository.flush();
    }

    protected abstract Entity newEntity();

    protected abstract void apply(Entity entity, Request request);

    protected abstract Response toDto(Entity entity);

    protected static <T> T requireReference(JpaRepository<T, UUID> repository, UUID id, String field) {
        return repository.findById(id).orElseThrow(() -> new CatalogReferenceNotFoundException(field, id));
    }

    private Entity find(UUID id) {
        return repository.findById(id).orElseThrow(() -> new CatalogRecordNotFoundException(resourceName, id));
    }
}
