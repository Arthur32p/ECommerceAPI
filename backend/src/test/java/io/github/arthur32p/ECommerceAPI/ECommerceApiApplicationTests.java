package io.github.arthur32p.ECommerceAPI;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ECommerceApiApplicationTests {

	@LocalServerPort
	private int port;

	@Test
	void contextLoads() {
	}

	@Test
	void openApiDocsShouldBeAvailable() throws Exception {
		HttpClient client = HttpClient.newHttpClient();

		HttpResponse<String> docsResponse = client.send(
				HttpRequest.newBuilder()
						.uri(URI.create("http://localhost:" + port + "/api/v1/v3/api-docs"))
						.GET()
						.build(),
				HttpResponse.BodyHandlers.ofString()
		);

		assertThat(docsResponse.statusCode()).isEqualTo(200);
		assertThat(docsResponse.body())
				.contains("\"openapi\"")
				.contains("/produtos")
				.contains("/checkout");

		HttpResponse<String> swaggerConfigResponse = client.send(
				HttpRequest.newBuilder()
						.uri(URI.create("http://localhost:" + port + "/api/v1/v3/api-docs/swagger-config"))
						.GET()
						.build(),
				HttpResponse.BodyHandlers.ofString()
		);

		assertThat(swaggerConfigResponse.statusCode()).isEqualTo(200);
		assertThat(swaggerConfigResponse.body()).contains("/api/v1/v3/api-docs");

		HttpResponse<String> swaggerUiResponse = client.send(
				HttpRequest.newBuilder()
						.uri(URI.create("http://localhost:" + port + "/api/v1/swagger-ui/index.html"))
						.GET()
						.build(),
				HttpResponse.BodyHandlers.ofString()
		);

		assertThat(swaggerUiResponse.statusCode()).isEqualTo(200);
		assertThat(swaggerUiResponse.body()).contains("Swagger UI");
	}

}
