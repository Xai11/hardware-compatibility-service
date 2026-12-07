package xai11.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import xai11.dto.InterfaceProfileDto;
import xai11.dto.InterfaceProfileRequest;
import xai11.dto.PageResponse;
import xai11.services.InterfaceProfileService;

@RestController
@RequestMapping("/api/interface-profiles")
@Tag(name = "Профили интерфейсов", description = "Разъём, стандарт и версия интерфейса.")
public class InterfaceProfileController {

    private final InterfaceProfileService service;

    public InterfaceProfileController(InterfaceProfileService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(operationId = "listInterfaceProfiles", summary = "Получить список записей",
            description = "Нумерация с нуля, сортировка по UUID по возрастанию. За пределами списка items пуст.")
    public PageResponse<InterfaceProfileDto> list(
            @Parameter(description = "Номер страницы, начиная с нуля")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Число записей на странице")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return service.list(page, size);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getInterfaceProfile", summary = "Получить запись по UUID")
    public InterfaceProfileDto get(@Parameter(description = "UUID записи") @PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createInterfaceProfile", summary = "Создать запись",
            description = "Создаёт запись и возвращает присвоенный UUID.")
    public ResponseEntity<InterfaceProfileDto> create(@Valid @RequestBody InterfaceProfileRequest request) {
        InterfaceProfileDto created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(operationId = "updateInterfaceProfile", summary = "Полностью обновить запись",
            description = "Заменяет все изменяемые поля записи. UUID записи сохраняется.")
    public InterfaceProfileDto update(
            @Parameter(description = "UUID записи") @PathVariable UUID id,
            @Valid @RequestBody InterfaceProfileRequest request
    ) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteInterfaceProfile", summary = "Удалить запись",
            description = "Если на запись ссылаются другие записи каталога, возвращается конфликт.")
    public void delete(@Parameter(description = "UUID записи") @PathVariable UUID id) {
        service.delete(id);
    }
}
