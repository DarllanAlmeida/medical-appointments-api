package medical_appointments_api.agent;

import medical_appointments_api.agent.llm.LlmAgent;
import medical_appointments_api.harness.ToolRegistry;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Guards the harness invariant that an Agent only proposes decisions: it must never hold a
 * reference to the ToolRegistry (the authoritative execution boundary) nor to any Service or
 * Repository, since that would let it execute capabilities without going through the Harness.
 */
class AgentArchitectureTest {

    private final List<Class<? extends Agent>> agentImplementations = List.of(
            DeterministicAgent.class,
            LlmAgent.class
    );

    @Test
    void noAgentImplementationDeclaresAFieldOfAnExecutionOrPersistenceType() {
        for (Class<? extends Agent> agentClass : agentImplementations) {
            for (Field field : agentClass.getDeclaredFields()) {
                assertThat(isForbiddenType(field.getType()))
                        .as("%s declares a forbidden dependency in field '%s' of type %s",
                                agentClass.getSimpleName(), field.getName(), field.getType())
                        .isFalse();
            }
        }
    }

    @Test
    void noAgentImplementationDeclaresAConstructorParameterOfAnExecutionOrPersistenceType() {
        for (Class<? extends Agent> agentClass : agentImplementations) {
            for (Constructor<?> constructor : agentClass.getDeclaredConstructors()) {
                for (Class<?> parameterType : constructor.getParameterTypes()) {
                    assertThat(isForbiddenType(parameterType))
                            .as("%s has a constructor depending on the forbidden type %s",
                                    agentClass.getSimpleName(), parameterType)
                            .isFalse();
                }
            }
        }
    }

    private boolean isForbiddenType(Class<?> type) {
        String packageName = type.getPackageName();
        return type.equals(ToolRegistry.class)
                || packageName.equals("medical_appointments_api.service")
                || packageName.equals("medical_appointments_api.repository");
    }
}
