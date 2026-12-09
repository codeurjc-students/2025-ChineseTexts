package com.chinesereads.backend.docs;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

/**
 * Regenerates the REST API documentation stored in {@code docs/api}:
 * the OpenAPI specification ({@code api-docs.yaml}) and a standalone HTML page
 * ({@code api-docs.html}).
 *
 * <p>It only runs when the {@code openapi} Maven profile is active, because that
 * profile is the one that adds the OpenAPI library:
 * {@code ./mvnw -Popenapi -Dtest=OpenApiDocsGenerator test}. In the default build
 * the class is skipped, so it never affects the regular test run.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "springdoc.api-docs.enabled=true",
                "springdoc.writer-with-order-by-keys=true"
        })
@ActiveProfiles("test")
@EnabledIf("openApiLibraryAvailable")
class OpenApiDocsGenerator {

    private static final Path OUTPUT_DIR = Path.of("..", "docs", "api");
    private static final String TITLE = "ChineseReads REST API";
    private static final String VERSION = "1.0.0";

    @LocalServerPort
    int port;

    static boolean openApiLibraryAvailable() {
        try {
            Class.forName("org.springdoc.core.configuration.SpringDocConfiguration");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Test
    void generateApiDocs() throws Exception {
        RestClient client = RestClient.create("http://localhost:" + port);

        String yaml = client.get().uri("/v3/api-docs.yaml").retrieve().body(String.class)
                .replace("title: OpenAPI definition", "title: " + TITLE)
                .replace("version: v0", "version: " + VERSION)
                .replace("description: Generated server url", "description: Local server");
        String json = client.get().uri("/v3/api-docs").retrieve().body(String.class)
                .replace("\"title\":\"OpenAPI definition\"", "\"title\":\"" + TITLE + "\"")
                .replace("\"version\":\"v0\"", "\"version\":\"" + VERSION + "\"")
                .replace("\"description\":\"Generated server url\"", "\"description\":\"Local server\"");

        Files.createDirectories(OUTPUT_DIR);
        Files.writeString(OUTPUT_DIR.resolve("api-docs.yaml"), localServer(yaml), StandardCharsets.UTF_8);
        Files.writeString(OUTPUT_DIR.resolve("api-docs.html"), htmlPage(localServer(json)), StandardCharsets.UTF_8);
    }

    /** The test server listens on a random port; the documented server is the local one. */
    private String localServer(String spec) {
        return spec.replace("http://localhost:" + port, "http://localhost:8080");
    }

    /** Standalone page: the specification is embedded and Swagger UI is loaded from a CDN. */
    private String htmlPage(String json) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>ChineseReads REST API</title>
                  <link rel="stylesheet" href="https://unpkg.com/swagger-ui-dist@5/swagger-ui.css">
                </head>
                <body>
                  <div id="swagger-ui"></div>
                  <script src="https://unpkg.com/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
                  <script>
                    const spec = %s;
                    window.onload = () => {
                      SwaggerUIBundle({ spec: spec, dom_id: '#swagger-ui', supportedSubmitMethods: [] });
                    };
                  </script>
                </body>
                </html>
                """.formatted(json.replace("</", "<\\/"));
    }
}
