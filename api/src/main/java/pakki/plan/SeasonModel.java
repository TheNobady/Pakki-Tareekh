package pakki.plan;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.CpModel;
import com.google.ortools.sat.CpSolver;
import com.google.ortools.sat.LinearExpr;
import com.google.ortools.sat.LinearExprBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import pakki.season.Baler;
import pakki.season.Buyer;
import pakki.season.Lot;
import pakki.season.MockData;
import pakki.season.Travel;

/**
 * The season as yes/no questions for the solver, plus the limits that the answers must respect.
 * It holds no goal. The planner decides what to make small.
 */
final class SeasonModel {

    /** Does this baler pack this lot on this day? */
    private record Pack(BoolVar yes, Lot lot, Baler baler, int day) {}

    /** Do the trucks take this lot to this buyer on this day? */
    private record Lift(BoolVar yes, Lot lot, Buyer buyer, int day) {}

    final CpModel model = new CpModel();

    private final MockData data;
    private final List<Stop> stops;
    private final Past past;
    private final List<Pack> packs = new ArrayList<>();
    private final List<Lift> lifts = new ArrayList<>();
    /** What it costs to work this many days before the sow-by day. The last day costs most, 6 days or more are free. */
    private static final int[] THIN_MARGIN = {100, 45, 20, 8, 3, 1, 0};

    /** Is this lot collected? By lot ID. */
    private final Map<String, BoolVar> collected = new HashMap<>();

    SeasonModel(MockData data, List<Stop> stops, Past past) {
        this.data = data;
        this.stops = stops;
        this.past = past;
        for (Lot lot : data.lots()) {
            addQuestions(lot);
            addLotLimits(lot);
        }
        addBalerLimits();
        addTruckLimits();
        addBuyerLimits();
    }

    /**
     * Only days inside the lot's window get a question, so no answer can break the window.
     * Past days, past work and stopped balers (L7) get no question either.
     */
    private void addQuestions(Lot lot) {
        collected.put(lot.id(), model.newBoolVar("collected " + lot.id()));
        if (past.isDone(lot.id())) {
            return;
        }
        for (int day = firstDay(lot); day <= lot.sowByDay(); day++) {
            for (Baler baler : data.balers()) {
                int today = day;
                if (past.isPacked(lot.id()) || stops.stream().anyMatch(stop -> stop.covers(baler.id(), today))) {
                    continue;
                }
                String name = "pack %s %s %d".formatted(lot.id(), baler.id(), day);
                packs.add(new Pack(model.newBoolVar(name), lot, baler, day));
            }
            for (Buyer buyer : data.buyers()) {
                String name = "lift %s %s %d".formatted(lot.id(), buyer.id(), day);
                lifts.add(new Lift(model.newBoolVar(name), lot, buyer, day));
            }
        }
    }

    /** L1: a collected lot is packed once and lifted once. L2: it is packed before it is lifted. */
    private void addLotLimits(Lot lot) {
        BoolVar isCollected = collected.get(lot.id());
        if (past.isDone(lot.id())) {
            model.addEquality(isCollected, 1);
            return;
        }
        model.addEquality(countLifts(lift -> lift.lot == lot), isCollected);
        if (past.isPacked(lot.id())) {
            return;
        }
        model.addEquality(countPacks(pack -> pack.lot == lot), isCollected);
        for (int day = firstDay(lot); day < lot.sowByDay(); day++) {
            int today = day;
            // If it is lifted by today, it must be packed by today.
            model.addLessOrEqual(
                    countLifts(lift -> lift.lot == lot && lift.day <= today),
                    countPacks(pack -> pack.lot == lot && pack.day <= today));
        }
    }

    /** L3 */
    private void addBalerLimits() {
        for (Baler baler : data.balers()) {
            for (int day = 0; day <= MockData.LAST_DAY; day++) {
                LinearExprBuilder tonnes = LinearExpr.newBuilder();
                for (Pack pack : packs) {
                    if (pack.baler == baler && pack.day == day) {
                        tonnes.addTerm(pack.yes, pack.lot.tonnes());
                    }
                }
                for (Lot lot : data.lots()) {
                    LotPlan done = past.work().get(lot.id());
                    if (done != null && done.balerId().equals(baler.id()) && done.baleDay() == day) {
                        tonnes.add(lot.tonnes()); // A tapped job already used a part of today.
                    }
                }
                model.addLessOrEqual(tonnes, Limits.BALER_TONNES_PER_DAY);
            }
        }
    }

    /** L4. The solver needs whole numbers, so hours are counted in hundredths and rounded up. */
    private void addTruckLimits() {
        for (int day = 0; day <= MockData.LAST_DAY; day++) {
            LinearExprBuilder hundredths = LinearExpr.newBuilder();
            for (Lift lift : lifts) {
                if (lift.day == day) {
                    hundredths.addTerm(lift.yes, hundredths(lift.lot, lift.buyer));
                }
            }
            long available = data.trucks() * Limits.HOURS_PER_TRUCK_PER_DAY * 100L;
            long used = 0;
            for (Lot lot : data.lots()) {
                for (Buyer buyer : data.buyers()) {
                    if (past.wasLifted(lot.id(), buyer.id(), day)) {
                        used += hundredths(lot, buyer);
                    }
                }
            }
            // Finished work did fit, even if rounding up makes it look a little too much.
            model.addLessOrEqual(hundredths, Math.max(0, available - used));
        }
    }

    private static long hundredths(Lot lot, Buyer buyer) {
        return (long) Math.ceil(Travel.truckHours(lot, buyer) * 100);
    }

    /** L5 and L6 */
    private void addBuyerLimits() {
        for (Buyer buyer : data.buyers()) {
            LinearExprBuilder total = LinearExpr.newBuilder();
            for (Lot lot : data.lots()) {
                if (past.isDone(lot.id()) && past.work().get(lot.id()).buyerId().equals(buyer.id())) {
                    total.add(lot.tonnes()); // Already delivered.
                }
            }
            for (int day = 0; day <= MockData.LAST_DAY; day++) {
                LinearExprBuilder daily = LinearExpr.newBuilder();
                for (Lift lift : lifts) {
                    if (lift.buyer == buyer && lift.day == day) {
                        daily.addTerm(lift.yes, lift.lot.tonnes());
                        total.addTerm(lift.yes, lift.lot.tonnes());
                    }
                }
                for (Lot lot : data.lots()) {
                    if (past.wasLifted(lot.id(), buyer.id(), day)) {
                        daily.add(lot.tonnes());
                    }
                }
                model.addLessOrEqual(daily, buyer.dailyTonnes());
            }
            model.addLessOrEqual(total, buyer.totalTonnes());
        }
    }

    /** Goal: farmers whose date does not hold. dates has the clear-by day of each lot that has one. */
    LinearExpr brokenDates(Map<String, Integer> dates) {
        LinearExprBuilder broken = LinearExpr.newBuilder();
        for (Lot lot : data.lots()) {
            Integer clearByDay = dates.get(lot.id());
            if (clearByDay != null && !past.isDone(lot.id())) {
                broken.add(1);
                broken.addTerm(countLifts(lift -> lift.lot == lot && lift.day <= clearByDay), -1);
            }
        }
        return broken.build();
    }

    /** Goal: tonnes left in the fields. */
    LinearExpr strawLeft() {
        LinearExprBuilder tonnes = LinearExpr.newBuilder();
        for (Lot lot : data.lots()) {
            tonnes.add(lot.tonnes());
            tonnes.addTerm(collected.get(lot.id()), -lot.tonnes());
        }
        return tonnes.build();
    }

    /** Goal: truck distance still to drive, in whole metres. */
    LinearExpr truckMetres() {
        LinearExprBuilder metres = LinearExpr.newBuilder();
        for (Lift lift : lifts) {
            metres.addTerm(lift.yes, Math.round(Travel.truckKm(lift.lot, lift.buyer) * 1000));
        }
        return metres.build();
    }

    /**
     * Goal: work with few spare days before the sow-by day. The bale day counts double, because a late baler
     * also delays the truck. The small day terms pull work earlier, and keep bales in the field for less time.
     */
    LinearExpr thinMargins() {
        LinearExprBuilder cost = LinearExpr.newBuilder();
        for (Pack pack : packs) {
            cost.addTerm(pack.yes, 2 * thinMargin(pack.lot, pack.day) + pack.day);
        }
        for (Lift lift : lifts) {
            cost.addTerm(lift.yes, thinMargin(lift.lot, lift.day) + 2 * lift.day);
        }
        return cost.build();
    }

    private static int thinMargin(Lot lot, int day) {
        return THIN_MARGIN[Math.min(THIN_MARGIN.length - 1, lot.sowByDay() - day)];
    }

    /** Tells the solver where to start looking. It is only advice. */
    void hint(List<LotPlan> lotPlans) {
        Map<String, LotPlan> byLot = new HashMap<>();
        for (LotPlan lotPlan : lotPlans) {
            // Here a lot that is packed but never lifted counts as not collected at all.
            if (lotPlan.liftDay() != null) {
                byLot.put(lotPlan.lotId(), lotPlan);
            }
        }
        model.clearHints();
        collected.forEach((lotId, yes) -> model.addHint(yes, byLot.containsKey(lotId) ? 1 : 0));
        for (Pack pack : packs) {
            LotPlan plan = byLot.get(pack.lot.id());
            boolean yes = plan != null && plan.balerId().equals(pack.baler.id()) && plan.baleDay() == pack.day;
            model.addHint(pack.yes, yes ? 1 : 0);
        }
        for (Lift lift : lifts) {
            LotPlan plan = byLot.get(lift.lot.id());
            boolean yes = plan != null && plan.buyerId().equals(lift.buyer.id()) && plan.liftDay() == lift.day;
            model.addHint(lift.yes, yes ? 1 : 0);
        }
    }

    /** Turns the solver's yes answers back into one entry for each lot. */
    List<LotPlan> read(CpSolver solver) {
        Map<String, Pack> packOf = new HashMap<>();
        Map<String, Lift> liftOf = new HashMap<>();
        packs.stream().filter(pack -> solver.booleanValue(pack.yes)).forEach(pack -> packOf.put(pack.lot.id(), pack));
        lifts.stream().filter(lift -> solver.booleanValue(lift.yes)).forEach(lift -> liftOf.put(lift.lot.id(), lift));

        List<LotPlan> lotPlans = new ArrayList<>();
        for (Lot lot : data.lots()) {
            Pack pack = packOf.get(lot.id());
            Lift lift = liftOf.get(lot.id());
            LotPlan before = past.work().get(lot.id());
            if (past.isDone(lot.id())) {
                lotPlans.add(before);
                continue;
            }
            // A lot packed in the past keeps its bale slot, even if no truck can take it now.
            String balerId = before != null ? before.balerId() : pack != null ? pack.baler.id() : null;
            Integer baleDay = before != null ? before.baleDay() : pack != null ? (Integer) pack.day : null;
            lotPlans.add(lift == null
                    ? new LotPlan(lot.id(), balerId, baleDay, null, null)
                    : new LotPlan(lot.id(), balerId, baleDay, lift.buyer.id(), lift.day));
        }
        return lotPlans;
    }

    /** How many yes/no questions the solver must answer. */
    int decisions() {
        return collected.size() + packs.size() + lifts.size();
    }

    private int firstDay(Lot lot) {
        return Math.max(lot.readyDay(), past.fromDay());
    }

    private LinearExpr countPacks(Predicate<Pack> wanted) {
        return LinearExpr.sum(packs.stream().filter(wanted).map(Pack::yes).toArray(BoolVar[]::new));
    }

    private LinearExpr countLifts(Predicate<Lift> wanted) {
        return LinearExpr.sum(lifts.stream().filter(wanted).map(Lift::yes).toArray(BoolVar[]::new));
    }
}
