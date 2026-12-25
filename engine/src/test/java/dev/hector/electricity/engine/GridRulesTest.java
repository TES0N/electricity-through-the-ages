package dev.hector.electricity.engine;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GridRulesTest {
    private static final UUID PLAYER = new UUID(1, 2);

    private static EnergyStore.Store battery(double stored) {
        return new EnergyStore.Store(stored, 1000, EnergyStore.BATTERY_WATTS, true);
    }

    private static EnergyStore.Store cell(double stored) {
        return new EnergyStore.Store(stored, 1000, EnergyStore.CELL_WATTS, false);
    }

    @Test
    void aBatteryNeverChargesItself() {
        assertEquals(500.0, EnergyStore.settle(List.of(battery(500)), 0, 0, 0, 1)[0]);
        assertEquals(480.0, EnergyStore.settle(List.of(battery(500)), 0, 0, 20, 1)[0]);
    }

    @Test
    void aBatteryRunsOutAndStopsAtZero() {
        assertEquals(0.0, EnergyStore.settle(List.of(battery(10)), 0, 0, 100, 1)[0]);
    }

    @Test
    void onlyDcSurplusChargesABattery() {
        assertEquals(550.0, EnergyStore.settle(List.of(battery(500)), 100, 100, 50, 1)[0]);
        assertEquals(500.0, EnergyStore.settle(List.of(battery(500)), 100, 0, 50, 1)[0]);
        assertEquals(1000.0, EnergyStore.settle(List.of(battery(990)), 100, 100, 0, 1)[0]);
    }

    @Test
    void cellsDrainAfterBatteriesAndNeverRecharge() {
        double[] after = EnergyStore.settle(List.of(cell(500), battery(500)), 0, 0, 220, 1);
        assertEquals(480.0, after[0]);
        assertEquals(300.0, after[1]);
        assertEquals(500.0, EnergyStore.settle(List.of(cell(500)), 100, 100, 0, 1)[0]);
    }

    @Test
    void aGeneratorIsNeededOnlyWhileSomethingTakesPower() {
        assertFalse(EnergyStore.takesPower(List.of(), true, 0));
        assertTrue(EnergyStore.takesPower(List.of(), true, 20));
        assertTrue(EnergyStore.takesPower(List.of(battery(500)), true, 0));
        assertFalse(EnergyStore.takesPower(List.of(battery(1000)), true, 0));
        assertFalse(EnergyStore.takesPower(List.of(battery(500)), false, 0));
        assertFalse(EnergyStore.takesPower(List.of(cell(500)), true, 0));
    }

    @Test
    void onlyChargeThatDiffersFromANewBlockIsRemembered() {
        assertFalse(EnergyStore.differsFromNew(0, 1000, true));
        assertTrue(EnergyStore.differsFromNew(500, 1000, true));
        assertTrue(EnergyStore.differsFromNew(1000, 1000, true));
        assertFalse(EnergyStore.differsFromNew(1000, 1000, false));
        assertTrue(EnergyStore.differsFromNew(500, 1000, false));
        assertTrue(EnergyStore.differsFromNew(0, 1000, false));
    }

    @Test
    void runningPointsReturnEveryHour() {
        ProgressLedger ledger = new ProgressLedger();
        for (int i = 0; i < 100; i++) {
            ledger.addRunning(PLAYER, i * 10L);
        }
        assertEquals(ElectricityLevel.RUNNING_POINTS_PER_HOUR_CAP, ledger.points(PLAYER));
        assertTrue(ledger.addRunning(PLAYER, ProgressLedger.TICKS_PER_HOUR));
        assertEquals(ElectricityLevel.RUNNING_POINTS_PER_HOUR_CAP + 1, ledger.points(PLAYER));
    }

    @Test
    void placingTheSameBlockAgainEarnsNothing() {
        ProgressLedger ledger = new ProgressLedger();
        assertTrue(ledger.addOnce(PLAYER, 4, "place:arc_lamp"));
        assertFalse(ledger.addOnce(PLAYER, 4, "place:arc_lamp"));
        assertEquals(12, ledger.points(PLAYER));
    }

    @Test
    void progressSurvivesARestart() {
        ProgressLedger ledger = new ProgressLedger();
        ledger.addOnce(PLAYER, 4, "place:arc_lamp");
        ledger.add(PLAYER, 3, "craft:a/b");
        for (int i = 0; i < 40; i++) {
            ledger.addRunning(PLAYER, 5);
        }
        ProgressLedger loaded = ProgressLedger.fromMap(ledger.toMap());
        assertEquals(ledger.points(PLAYER), loaded.points(PLAYER));
        assertFalse(loaded.addOnce(PLAYER, 4, "place:arc_lamp"));
        assertFalse(loaded.addRunning(PLAYER, 6));
        assertEquals(ledger.toMap(), loaded.toMap());
    }

    @Test
    void progressFromAnOlderWorldLoads() {
        assertEquals(240, ProgressLedger.fromMap(Map.of(PLAYER.toString(), 240)).points(PLAYER));
    }

    @Test
    void aFuseSeesOnlyItsOwnBranch() {
        // 0 source - 1 cable - 2 fuse - 3 load, with a second load 4 on the cable.
        List<List<Integer>> links = List.of(List.of(1), List.of(0, 2, 4), List.of(1, 3), List.of(2), List.of(1));
        double[] supply = {800, 0, 0, 0, 0};
        double[] demand = {0, 0, 0, 200, 300};
        assertEquals(200.0, Protection.wattsThrough(links, supply, demand, 2));
        assertEquals(500.0, Protection.wattsThrough(links, supply, demand, 1));
    }

    @Test
    void aBypassedFuseCarriesNothing() {
        List<List<Integer>> links = List.of(List.of(1, 2), List.of(0, 2), List.of(0, 1));
        assertEquals(0.0, Protection.wattsThrough(links, new double[]{100, 0, 0}, new double[]{0, 0, 100}, 1));
    }

    @Test
    void onePileCannotRunManyMachines() {
        List<NetworkSolver.Source> pile = List.of(new NetworkSolver.Source(CurrentKind.DC, 12, 40, 60));
        NetworkSolver.Load crusher = new NetworkSolver.Load("ore_crusher", CurrentKind.DC, 12, 24, 60);
        assertEquals(LoadStatus.RUNNING, NetworkSolver.solve(pile, List.of(crusher), WireMaterial.RUBBER_COPPER, 1).loads().getFirst().status());
        for (NetworkSolver.LoadResult result : NetworkSolver.solve(pile, java.util.Collections.nCopies(10, crusher), WireMaterial.RUBBER_COPPER, 1).loads()) {
            assertEquals(LoadStatus.SHORT_SUPPLY, result.status());
            assertEquals(0.0, result.speed());
        }
    }

    @Test
    void everyFueledGeneratorHasAFuel() {
        for (GeneratorSpec generator : Catalogs.GENERATORS) {
            boolean burns = List.of("steam", "gas", "combustion").contains(generator.family())
                    || generator.id().equals("gas_turbine") || generator.id().equals("combined_cycle_turbine");
            assertEquals(burns, !FuelTable.fuelsFor(generator.id()).isEmpty(), generator.id());
        }
    }

    @Test
    void portableBatteryMovesWholeUnits() {
        double unit = PortableCharge.WATT_SECONDS_PER_UNIT;
        assertEquals(2, PortableCharge.unitsToMove(unit * 2.9, unit * 50, 100));
        assertEquals(0, PortableCharge.unitsToMove(unit * 5, 0, 100));
        assertEquals(100, PortableCharge.unitsToMove(unit * 500, unit * 500, 100));
    }
}
