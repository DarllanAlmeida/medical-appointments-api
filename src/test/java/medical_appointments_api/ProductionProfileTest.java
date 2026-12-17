package medical_appointments_api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Proves application-prod.properties layers onto the test config without any property binding
 * error or missing bean — the same kind of regression a typo or a misplaced key would cause.
 * Still runs against the H2 test datasource (spring.flyway.enabled=false, etc. from
 * src/test/resources/application.properties); it does not exercise a real MySQL connection.
 */
@SpringBootTest(properties = "spring.profiles.active=prod")
class ProductionProfileTest {

    @Test
    void contextLoadsWithTheProdProfileActive() {
    }
}
