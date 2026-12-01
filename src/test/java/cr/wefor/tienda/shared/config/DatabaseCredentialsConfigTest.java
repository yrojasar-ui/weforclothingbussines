package cr.wefor.tienda.shared.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class DatabaseCredentialsConfigTest {

    @Test
    void rechazaPerfilLocalSinVariablesRequeridasYSinImprimirSecretos() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("local");
        env.setProperty("DB_NAME", "wefor");
        env.setProperty("DB_USER", "wefor_app");
        env.setProperty("DB_PASSWORD", "   ");
        env.setProperty("DB_PORT", "5432");

        assertThatThrownBy(() -> DatabaseCredentialsConfig.validate(env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DB_PASSWORD")
                .hasMessageNotContaining("wefor_app");
    }

    @Test
    void rechazaPuertoInvalidoEnPerfilLocal() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("local");
        env.setProperty("DB_NAME", "wefor");
        env.setProperty("DB_USER", "wefor_app");
        env.setProperty("DB_PASSWORD", "secreto-no-visible");
        env.setProperty("DB_PORT", "no-numerico");

        assertThatThrownBy(() -> DatabaseCredentialsConfig.validate(env))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DB_PORT")
                .hasMessageNotContaining("secreto-no-visible");
    }

    @Test
    void aceptaPerfilLocalConVariablesCompletas() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("local");
        env.setProperty("DB_NAME", "wefor");
        env.setProperty("DB_USER", "wefor_app");
        env.setProperty("DB_PASSWORD", "secreto-local");
        env.setProperty("DB_PORT", "5432");
        env.setProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/wefor");
        env.setProperty("spring.datasource.username", "wefor_app");
        env.setProperty("spring.datasource.password", "secreto-local");

        assertThatCode(() -> DatabaseCredentialsConfig.validate(env))
                .doesNotThrowAnyException();
    }
}
