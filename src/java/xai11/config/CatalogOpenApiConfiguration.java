package xai11.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogOpenApiConfiguration {

    private static final String PROBLEM_SCHEMA = "CatalogProblem";
    private static final Set<String> STANDALONE_RESOURCES = Set.of(
            "/api/components", "/api/interface-profiles", "/api/signal-modes");

    private static final Set<String> CRUD_RESOURCES = Set.of(
            "/api/components", "/api/ports", "/api/interface-profiles", "/api/signal-modes",
            "/api/port-modes", "/api/connection-rules", "/api/internal-transitions");

    @Bean
    OpenAPI catalogOpenApi() {
        var problem = new ObjectSchema()
                .addProperty("type", new StringSchema().format("uri-reference"))
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema())
                .addProperty("instance", new StringSchema().format("uri-reference"))
                .addProperty("code", new StringSchema().description("Код ошибки каталога."));
        return new OpenAPI()
                .info(new Info().title("Каталог аппаратных компонентов").version("1.0")
                        .description("Управление компонентами, интерфейсами, режимами и правилами соединения."))
                .components(new Components().addSchemas(PROBLEM_SCHEMA, problem));
    }

    @Bean
    OpenApiCustomizer catalogCrudResponses() {
        return api -> api.getPaths().forEach((path, item) -> {
            boolean itemPath = path.endsWith("/{id}");
            String collection = itemPath ? path.substring(0, path.lastIndexOf('/')) : path;

            if (!CRUD_RESOURCES.contains(collection)) {
                return;
            }

            item.readOperationsMap().forEach((method, operation) -> {
                var responses = operation.getResponses();
                responses.addApiResponse("400", problem("Некорректный формат или параметры запроса."));
                if (itemPath) {
                    responses.addApiResponse("404", problem("Запись с указанным UUID отсутствует."));
                }
                if (method == PathItem.HttpMethod.POST || method == PathItem.HttpMethod.PUT) {
                    responses.addApiResponse("409", problem("Дубликат или нарушение ограничения каталога."));
                    if (!STANDALONE_RESOURCES.contains(collection)) {
                        responses.addApiResponse("422", problem("Связанная запись из запроса отсутствует."));
                    }
                }
                if (method == PathItem.HttpMethod.POST) {
                    responses.get("201").description("Запись создана.")
                            .addHeaderObject("Location", new Header().description("Адрес созданной записи.")
                                    .schema(new StringSchema().format("uri")));
                }
                if (method == PathItem.HttpMethod.DELETE) {
                    responses.get("204").description("Запись удалена.");
                    responses.addApiResponse("409", problem("На запись ссылаются другие записи каталога."));
                }
            });
        });
    }

    private static ApiResponse problem(String description) {
        return new ApiResponse().description(description)
                .content(new Content().addMediaType("application/problem+json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + PROBLEM_SCHEMA))));
    }
}
