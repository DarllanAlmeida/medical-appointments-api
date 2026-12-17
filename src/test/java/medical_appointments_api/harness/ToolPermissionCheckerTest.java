package medical_appointments_api.harness;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ToolPermissionCheckerTest {

    private final ToolPermissionChecker checker = new ToolPermissionChecker(
            List.of(new AdminPermissionPolicy(), new SearchDoctorsPermissionPolicy())
    );

    @Test
    void allowsAdminForAnyTool() {
        Tool tool = toolNamed("some_other_tool");

        boolean allowed = checker.isAllowed(tool, ToolContext.create("admin"));

        assertThat(allowed).isTrue();
    }

    @Test
    void allowsDoctorForSearchDoctors() {
        Tool tool = toolNamed("search_doctors");

        boolean allowed = checker.isAllowed(tool, ToolContext.create("doctor"));

        assertThat(allowed).isTrue();
    }

    @Test
    void allowsPatientForSearchDoctors() {
        Tool tool = toolNamed("search_doctors");

        boolean allowed = checker.isAllowed(tool, ToolContext.create("patient"));

        assertThat(allowed).isTrue();
    }

    @Test
    void deniesWhenInvokedByIsNull() {
        Tool tool = toolNamed("search_doctors");

        boolean allowed = checker.isAllowed(tool, ToolContext.create());

        assertThat(allowed).isFalse();
    }

    @Test
    void deniesUnknownActorForSearchDoctors() {
        Tool tool = toolNamed("search_doctors");

        boolean allowed = checker.isAllowed(tool, ToolContext.create("stranger"));

        assertThat(allowed).isFalse();
    }

    @Test
    void deniesAllowedActorForADifferentTool() {
        Tool tool = toolNamed("some_other_tool");

        boolean allowed = checker.isAllowed(tool, ToolContext.create("doctor"));

        assertThat(allowed).isFalse();
    }

    @Test
    void deniesByDefaultWhenNoPolicyIsConfigured() {
        ToolPermissionChecker emptyChecker = new ToolPermissionChecker(List.of());
        Tool tool = toolNamed("any_tool");

        boolean allowed = emptyChecker.isAllowed(tool, ToolContext.create("admin"));

        assertThat(allowed).isFalse();
    }

    @Test
    void notApplicableFromOnePolicyDoesNotBlockAllowFromAnother() {
        ToolPermissionPolicy neverApplicable = (tool, context) -> ToolPermissionDecision.NOT_APPLICABLE;

        ToolPermissionChecker mixedChecker = new ToolPermissionChecker(
                List.of(neverApplicable, new AdminPermissionPolicy())
        );

        Tool tool = toolNamed("some_tool");

        boolean allowed = mixedChecker.isAllowed(tool, ToolContext.create("admin"));

        assertThat(allowed).isTrue();
    }

    @Test
    void aNewPermissionPolicyCanBeAddedWithoutModifyingTheChecker() {
        ToolPermissionPolicy auditorPolicy = (tool, context) ->
                "auditor".equals(context.getInvokedBy())
                        ? ToolPermissionDecision.ALLOW
                        : ToolPermissionDecision.NOT_APPLICABLE;

        ToolPermissionChecker extendedChecker = new ToolPermissionChecker(
                List.of(new AdminPermissionPolicy(), auditorPolicy)
        );

        Tool tool = toolNamed("some_new_tool");

        assertThat(extendedChecker.isAllowed(tool, ToolContext.create("auditor"))).isTrue();
        assertThat(extendedChecker.isAllowed(tool, ToolContext.create("someone_else"))).isFalse();
    }

    private Tool toolNamed(String name) {
        Tool tool = mock(Tool.class);
        when(tool.getName()).thenReturn(name);
        return tool;
    }
}
