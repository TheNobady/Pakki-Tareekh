package pakki.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import pakki.plan.Plan;
import pakki.plan.PlanKind;
import pakki.plan.SolverPlanner;
import pakki.plan.Stop;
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
    void theNextSeasonReusesThePlans() {
        when(solver.plan(any(), any(), any())).thenAnswer(call -> call.getArgument(2));
        List<Plan> first = seasons.makePlans(seasons.create(Level.FEW).id()).plans();
        List<Plan> second = seasons.makePlans(seasons.create(Level.FEW).id()).plans();

        assertThat(second).isEqualTo(first);
        verify(solver, times(1)).plan(any(), any(), any());
        seasons.makePlans(seasons.create(Level.TIGHT).id());
        verify(solver, times(2)).plan(any(), any(), any());
    }

    @Test
    void aFailedRepairKeepsThePlanAndTheDates() {
        Season draft = seasons.create(Level.FEW);
        // The urgent-first plan passes the checker, so it can stand in for ours.
        when(solver.plan(any(), any(), any())).thenAnswer(call -> call.getArgument(2));
        seasons.makePlans(draft.id());
        Season issued = seasons.giveDates(draft.id());
        when(solver.repair(any(), any(), any(), anyInt(), any())).thenReturn(Optional.empty());

        ApiException error = catchThrowableOfType(
                ApiException.class, () -> seasons.stopBaler(draft.id(), new Stop("B1", 5, 4)));

        assertThat(error.code).isEqualTo("PLAN_FAILED");
        assertThat(seasons.get(draft.id())).isEqualTo(issued);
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
