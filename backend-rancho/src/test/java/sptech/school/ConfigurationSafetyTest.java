package sptech.school;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigurationSafetyTest {

    @Test
    void secretsAreExternalizedAndEvaluationEmailDefaultsToDisabled() throws IOException {
        Properties properties = new Properties();
        try (var input = new ClassPathResource("application.properties").getInputStream()) {
            properties.load(input);
        }

        assertTrue("${JWT_SECRET}".equals(properties.getProperty("jwt.secret")),
                "JWT signing secret must be supplied externally");
        assertTrue("${MAIL_USERNAME:}".equals(properties.getProperty("spring.mail.username")),
                "SMTP username must not have a committed default");
        assertTrue("${MAIL_PASSWORD:}".equals(properties.getProperty("spring.mail.password")),
                "SMTP password must not have a committed default");
        assertTrue("${AVALIACAO_EMAIL_ENABLED:false}".equals(
                        properties.getProperty("rancho.avaliacao.email.enabled")),
                "Evaluation email must default to disabled");
        assertTrue("${AVALIACAO_EMAIL_TESTE:false}".equals(
                        properties.getProperty("rancho.avaliacao.email.teste")),
                "Evaluation email test mode must default to disabled");
    }
}
