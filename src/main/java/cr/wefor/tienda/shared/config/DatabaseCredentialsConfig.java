package cr.wefor.tienda.shared.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class DatabaseCredentialsConfig {

    private static final List<String> LOCAL_REQUIRED_KEYS = List.of(
            "DB_NAME",
            "DB_USER",
            "DB_PASSWORD",
            "DB_PORT"
    );

    @Bean
    static BeanFactoryPostProcessor databaseCredentialsValidator(Environment environment) {
        return beanFactory -> validate(environment);
    }

    public static void validate(Environment environment) {
        boolean localProfileActive = Arrays.asList(environment.getActiveProfiles()).contains("local");

        if (localProfileActive) {
            List<String> missing = new ArrayList<>();
            for (String key : LOCAL_REQUIRED_KEYS) {
                if (isMissingOrUnresolved(environment.getProperty(key))) {
                    missing.add(key);
                }
            }
            if (!missing.isEmpty()) {
                throw new IllegalStateException(
                        "Faltan variables requeridas para PostgreSQL en perfil local: "
                                + String.join(", ", missing)
                                + ". Definilas en ./.env o en el entorno del sistema."
                );
            }
            validatePort(environment.getProperty("DB_PORT"));
        }

        List<String> missingDatasource = new ArrayList<>();
        if (isMissingOrUnresolved(safeGetProperty(environment, "spring.datasource.url"))) {
            missingDatasource.add("spring.datasource.url");
        }
        if (isMissingOrUnresolved(safeGetProperty(environment, "spring.datasource.username"))) {
            missingDatasource.add("spring.datasource.username");
        }
        if (isMissingOrUnresolved(safeGetProperty(environment, "spring.datasource.password"))) {
            missingDatasource.add("spring.datasource.password");
        }
        if (!missingDatasource.isEmpty()) {
            throw new IllegalStateException(
                    "Faltan propiedades requeridas de conexion a base de datos: "
                            + String.join(", ", missingDatasource)
            );
        }
    }

    private static void validatePort(String rawPort) {
        try {
            int port = Integer.parseInt(rawPort.trim());
            if (port < 1 || port > 65535) {
                throw new IllegalStateException("DB_PORT debe estar en el rango 1..65535.");
            }
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("DB_PORT debe ser un numero entero valido entre 1 y 65535.");
        }
    }

    private static String safeGetProperty(Environment environment, String key) {
        try {
            return environment.getProperty(key);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static boolean isMissingOrUnresolved(String value) {
        return value == null || value.isBlank() || (value.contains("${") && value.contains("}"));
    }
}
