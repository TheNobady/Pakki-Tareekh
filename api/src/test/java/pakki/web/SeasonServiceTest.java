package pakki.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import pakki.plan.ManualPlanner;
import pakki.plan.Plan;
import pakki.plan.PlanKind;
import pakki.plan.SolverPlanner;
import pakki.plan.Stop;
import pakki.plan.Taps;
import pakki.promise.LotDate;
import pakki.season.InMemorySeasonStore;
import pakki.season.Level;
import pakki.season.Season;
import pakki.season.SeasonStore;

/** The two cases that a real solver almost never gives: a busy server and a bad plan. */
class SeasonServiceTest {

    private final SolverPlanner solver = mock(SolverPlanner.class);
    private final SeasonStore store = new InMemorySeasonStore();
    private final SeasonService seasons = new SeasonService(store, solver, null, 0);
    private final DriverService drivers = new DriverService(store, seasons);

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
        when(solver.repair(any(), any(), any(), anyInt(), any(), any())).thenReturn(Optional.empty());

        ApiException error = catchThrowableOfType(
                ApiException.class, () -> seasons.stopBaler(draft.id(), new Stop("B1", 5, 4)));

        assertThat(error.code).isEqualTo("PLAN_FAILED");
        // Only the version moved on: the breakdown was saved, and then taken back.
        assertThat(seasons.get(draft.id())).usingRecursiveComparison().ignoringFields("version").isEqualTo(issued);
    }

    @Test
    void aBreakdownFromTheDriverIsTheSameStopAsOnTheBoard() {
        when(solver.plan(any(), any(), any())).thenAnswer(call -> call.getArgument(2));
        when(solver.repair(any(), any(), any(), anyInt(), any(), any())).thenReturn(Optional.empty());
        Season onBoard = issuedOnDay(5);
        Season onPhone = issuedOnDay(5);

        catchThrowableOfType(ApiException.class, () -> seasons.stopBaler(onBoard.id(), new Stop("B1", 5, 4)));
        catchThrowableOfType(ApiException.class, () -> drivers.breakdown(onPhone.drivers().get(0).token(), 4));

        // Both times the solver gets exactly the same question.
        verify(solver, times(2)).repair(
                eq(onBoard.data()), eq(onBoard.currentPlan()), eq(List.of(new Stop("B1", 5, 4))), eq(5),
                eq(clearByDays(onBoard)), eq(Taps.NONE));
        // No new plan was found, so the old plan and dates stay.
        Season after = seasons.get(onPhone.id());
        assertThat(after.plans()).isEqualTo(onPhone.plans());
        assertThat(after.dates()).isEqualTo(onPhone.dates());
        assertThat(after.stops()).isEmpty();
        assertThat(after.openStops()).isEmpty();
    }

    @Test
    void nothingChangesWhileARepairRuns() {
        when(solver.plan(any(), any(), any())).thenAnswer(call -> call.getArgument(2));
        Season season = issuedOnDay(5);
        when(solver.repair(any(), any(), any(), anyInt(), any(), any())).thenAnswer(call -> {
            ApiException error = catchThrowableOfType(ApiException.class, () -> seasons.moveTo(season.id(), 6));
            assertThat(error.code).isEqualTo("BUSY");
            return Optional.empty();
        });

        catchThrowableOfType(ApiException.class, () -> seasons.stopBaler(season.id(), new Stop("B1", 5, 4)));

        assertThat(seasons.moveTo(season.id(), 6).currentDay()).isEqualTo(6);
    }

    /** Two balers break while the first repair is being worked out. That repair must not go live. */
    @Test
    void aRepairOfAnOldVersionIsNeverPublished() {
        when(solver.plan(any(), any(), any())).thenAnswer(call -> call.getArgument(2));
        when(solver.repair(any(), any(), any(), anyInt(), any(), any()))
                .thenAnswer(call -> Optional.of(ManualPlanner.phone(call.getArgument(0), call.getArgument(2))));
        List<UUID> started = new ArrayList<>();
        SeasonService withWorkflow = new SeasonService(store, solver, started::add, -15); // Does not wait.
        UUID id = issuedOnDay(0).id();
        catchThrowableOfType(ApiException.class, () -> withWorkflow.stopBaler(id, new Stop("B1", 14, 1)));
        RepairDraft first = withWorkflow.solveRepair(id);
        catchThrowableOfType(ApiException.class, () -> withWorkflow.stopBaler(id, new Stop("B2", 13, 1)));

        assertThat(withWorkflow.publishRepair(id, first, withWorkflow.testRepair(id, first))).isEmpty();
        withWorkflow.giveUpRepair(id, first.version());
        assertThat(seasons.get(id).openStops()).hasSize(2);

        // The next run solves both together, from the earlier day.
        RepairDraft second = withWorkflow.solveRepair(id);
        assertThat(second.fromDay()).isEqualTo(13);
        assertThat(withWorkflow.publishRepair(id, second, withWorkflow.testRepair(id, second))).isPresent();
        assertThat(seasons.get(id).stops()).containsExactly(new Stop("B1", 14, 1), new Stop("B2", 13, 1));
        assertThat(seasons.get(id).openStops()).isEmpty();
        // A step can run twice. The second time there is nothing left to publish.
        assertThat(withWorkflow.publishRepair(id, second, withWorkflow.testRepair(id, second))).isEmpty();
        assertThat(withWorkflow.solveRepair(id).stops()).isEmpty();
        assertThat(started).containsExactly(id, id);
    }

    @Test
    void withoutInngestInReachTheRepairRunsHere() {
        when(solver.plan(any(), any(), any())).thenAnswer(call -> call.getArgument(2));
        when(solver.repair(any(), any(), any(), anyInt(), any(), any()))
                .thenAnswer(call -> Optional.of(ManualPlanner.phone(call.getArgument(0), call.getArgument(2))));
        SeasonService noNetwork = new SeasonService(store, solver, id -> { throw new IllegalStateException(); }, 0);
        Season season = issuedOnDay(5);

        assertThat(noNetwork.stopBaler(season.id(), new Stop("B1", 5, 4)).stops()).hasSize(1);
    }

    private Season issuedOnDay(int day) {
        Season season = seasons.create(Level.TIGHT);
        seasons.makePlans(season.id());
        seasons.giveDates(season.id());
        return seasons.moveTo(season.id(), day);
    }

    private static Map<String, Integer> clearByDays(Season season) {
        return season.dates().stream()
                .filter(date -> date.clearByDay() != null)
                .collect(Collectors.toMap(LotDate::lotId, LotDate::clearByDay));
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
