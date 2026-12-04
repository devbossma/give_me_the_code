package dev.saberlabs.give_me_the_code.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Describes the API for springdoc's generated spec/Swagger UI: who it's for, and how to
 * authenticate. Registering the {@code bearerAuth} scheme here, and requiring it globally, is
 * what makes Swagger UI's "Authorize" button work for every endpoint except {@code /api/auth/**}
 * and {@code /actuator/health} (which really are open, so the lock icon on them is accurate too).
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI giveMeTheCodeOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Give Me The Code")
                        .description("A REST API that tracks daily LeetCode challenge attempts, "
                                + "backed by LeetCode's own public GraphQL endpoint.")
                        .version("v1"))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .name(BEARER_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("The token returned by POST /api/auth/register or /api/auth/login.")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
