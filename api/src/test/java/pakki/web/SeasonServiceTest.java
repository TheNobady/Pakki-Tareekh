package pakki.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import pakki.plan.Plan;
import pakki.plan.PlanKind;
import pakki.plan.SolverPlanner;
import pakki.season.InMemorySeasonStore;
import pakki.season.Level;
import pakki.season.Season;

/** The two cases that a real solver almost never gives: a busy server and a bad plan. */
class SeasonServiceTest {

    private final SolverPlanner solver = mock(SolverPlanner.class);
    private final SeasonService seasons = new SeasonService(new InMemorySeasonStore(), solver, 0);

    @Test
    void aSecondSolveIsToldTheServerIsBusy() {
        Season first = seasons.create(Level.FEW);
        Season second = seasons.create(Level.FEW);
        // While the first solve runs, someone asks for a second one.
        when(solver.plan(any(), any(), any())).thenAnswer(call -> seasons.makePlans(second.id()));

        ApiException error = catchThrowableOfType(ApiException.class, () -> seasons.makePlans(first.id()));

        assertThat(error.code).isEqualTo("BUSY");
    }

    @Test
    void aPlanThatFailsTheCheckerIsNotSaved() {
        Season season = seasons.create(Level.FEW);
        when(solver.plan(any(), any(), any())).thenReturn(new Plan(PlanKind.OURS, List.of(), 0, 0, true));

        ApiException error = catchThrowableOfType(ApiException.class, () -> seasons.makePlans(season.id()));

        assertThat(error.code).isEqualTo("PLAN_FAILED");
        assertThat(seasons.get(season.id())).isEqualTo(season);
    }

    @Test
    void theNextSolveCanRunAfterAnError() {
        Season season = seasons.create(Level.FEW);
        when(solver.plan(any(), any(), any())).thenReturn(new Plan(PlanKind.OURS, List.of(), 0, 0, true));

        for (int i = 0; i < 2; i++) {
            ApiException error = catchThrowableOfType(ApiException.class, () -> seasons.makePlans(season.id()));
            assertThat(error.code).isEqualTo("PLAN_FAILED");
        }
    }
}
