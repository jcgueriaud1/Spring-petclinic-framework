package org.springframework.samples.petclinic;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Starts the application on a free port. */
class PetClinicApplicationTests {

    private static PetClinicApplication.Server server;

    @BeforeAll
    static void start() throws Exception {
        server = PetClinicApplication.start(0);
    }

    @AfterAll
    static void stop() throws Exception {
        server.stop();
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + server.port() + path)).build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void servesVaadinBootstrapPage() throws Exception {
        HttpResponse<String> response = get("/");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("window.Vaadin");
    }

    @Test
    void servesTheStylesheet() throws Exception {
        HttpResponse<String> response = get("/styles/petclinic.css");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(".pc-navbar");
    }
}
