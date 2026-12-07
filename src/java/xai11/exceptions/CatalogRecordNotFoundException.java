package xai11.exceptions;

import java.util.UUID;

public class CatalogRecordNotFoundException extends ApplicationException {

    public CatalogRecordNotFoundException(String resource, UUID id) {
        super("Запись «%s» с UUID %s не найдена.".formatted(resource, id));
    }
}
