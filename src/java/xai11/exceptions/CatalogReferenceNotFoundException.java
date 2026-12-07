package xai11.exceptions;

import java.util.UUID;

public class CatalogReferenceNotFoundException extends ApplicationException {

    public CatalogReferenceNotFoundException(String field, UUID id) {
        super("Связанная запись для поля %s с UUID %s не найдена.".formatted(field, id));
    }
}
