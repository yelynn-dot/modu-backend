package com.example.modu;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ModuBackendApplicationTests {
	@Autowired
	private Environment environment;

	@Test
	void publicStatusAndSwaggerWorkWhileBusinessRoutesStayClosed() throws Exception {
		int port = environment.getRequiredProperty("local.server.port", Integer.class);
		try (HttpClient client = HttpClient.newHttpClient()) {
			HttpResponse<String> status = get(client, port, "/api/v1/system/status");
			assertEquals(200, status.statusCode());
			assertTrue(status.body().contains("\"status\":\"UP\""));

			HttpResponse<String> docs = get(client, port, "/v3/api-docs");
			assertEquals(200, docs.statusCode());
			assertTrue(docs.body().contains("/api/v1/system/status"));

			HttpResponse<String> privateRoute = get(client, port, "/api/v1/runs");
			assertEquals(401, privateRoute.statusCode());
			assertTrue(privateRoute.body().contains("UNAUTHORIZED"));
		}
	}

	private HttpResponse<String> get(HttpClient client, int port, String path) throws Exception {
		HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build();
		return client.send(request, HttpResponse.BodyHandlers.ofString());
	}

}
