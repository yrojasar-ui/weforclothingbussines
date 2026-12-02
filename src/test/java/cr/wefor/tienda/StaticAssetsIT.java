package cr.wefor.tienda;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StaticAssetsIT {

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17.12-alpine");

    @DynamicPropertySource
    static void configurarDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @LocalServerPort
    private int port;

    @Test
    void sirvePortadaYAssetOriginalCon200ContraPostgresSinEnv() {
        RestClient client = RestClient.create("http://localhost:" + port);

        ResponseEntity<String> home = client.get()
                .uri("/")
                .retrieve()
                .toEntity(String.class);

        assertThat(home.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(home.getHeaders().getContentType()).isNotNull();
        assertThat(home.getHeaders().getContentType().toString()).contains("text/html");
        assertThat(home.getBody()).contains("Wefor");

        ResponseEntity<byte[]> asset = client.get()
                .uri("/assets/washed-tee.webp")
                .retrieve()
                .toEntity(byte[].class);

        assertThat(asset.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(asset.getHeaders().getContentType()).isNotNull();
        assertThat(asset.getHeaders().getContentType().toString()).isEqualTo("image/webp");
        assertThat(asset.getBody()).hasSize(33886);
    }
}
