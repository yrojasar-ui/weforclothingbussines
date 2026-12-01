package cr.wefor.tienda;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class StaticAssetsIntegrationTest {

    @LocalServerPort
    private int port;

    @Test
    void sirvePortadaYAssetOriginalCon200SinArchivoEnv() {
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
