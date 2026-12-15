package com.example.floodmonitor.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * General OpenAPI information. The endpoint details come from the controller annotations.
 * Swagger UI: /swagger-ui.html, OpenAPI document: /v3/api-docs.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Flood Monitor REST API", version = "1.0.0",
                description = """
                        REST-Schnittstelle eines Hochwasser-Frühwarnsystems.

                        **Formate:** Alle Endpunkte liefern JSON (Standard) oder XML. Das Format wird
                        über den `Accept`-Header gewählt (`application/json` bzw. `application/xml`).
                        Andere Formate werden mit `406 Not Acceptable` beantwortet.

                        **Fehler:** Alle Fehler haben dieselbe Struktur (`ApiError`): timestamp, status,
                        error, message, path.

                        **Authentifizierung:** Lesende Endpunkte (GET) sind öffentlich. Schreibende
                        Endpunkte (POST, DELETE) erfordern den Header `X-API-Key`
                        (fehlt → 401, falsch → 403)."""),
        servers = @Server(url = "/", description = "Aktueller Server"))
@SecurityScheme(name = "ApiKeyAuth", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.HEADER,
        paramName = ApiKeyInterceptor.HEADER, description = "API-Key für schreibende Zugriffe")
public class OpenApiConfig {
}
