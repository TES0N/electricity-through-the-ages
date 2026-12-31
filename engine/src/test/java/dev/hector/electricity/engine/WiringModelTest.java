package dev.hector.electricity.engine;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WiringModelTest {
    @AfterEach
    void resetTuning() {
        Tuning.reset();
    }

    @Test
    void dcNeedsBothPolarities() {
        assertEquals(Circuits.Link.COMPLETE, Circuits.evaluate(Circuits.Kind.DC, EnumSet.of(Conductor.DC_POSITIVE, Conductor.DC_NEGATIVE)));
        assertEquals(Circuits.Link.PARTIAL, Circuits.evaluate(Circuits.Kind.DC, EnumSet.of(Conductor.DC_POSITIVE)));
        assertTrue(Circuits.warning(Circuits.Kind.DC, EnumSet.of(Conductor.DC_POSITIVE)).contains("negative"));
        assertEquals(Circuits.Link.NONE, Circuits.evaluate(Circuits.Kind.DC, EnumSet.of(Conductor.LINE_1, Conductor.NEUTRAL)));
    }

    @Test
    void singlePhaseNeedsLineAndNeutralOrTwoLines() {
        assertEquals(Circuits.Link.COMPLETE, Circuits.evaluate(Circuits.Kind.SINGLE_PHASE, EnumSet.of(Conductor.LINE_1, Conductor.NEUTRAL)));
        assertEquals(Circuits.Link.COMPLETE, Circuits.evaluate(Circuits.Kind.SINGLE_PHASE, EnumSet.of(Conductor.LINE_3, Conductor.NEUTRAL)));
        assertEquals(Circuits.Link.COMPLETE, Circuits.evaluate(Circuits.Kind.SINGLE_PHASE, EnumSet.of(Conductor.LINE_1, Conductor.LINE_2)));
        assertEquals(Circuits.Link.PARTIAL, Circuits.evaluate(Circuits.Kind.SINGLE_PHASE, EnumSet.of(Conductor.LINE_1)));
        assertEquals(Circuits.Link.PARTIAL, Circuits.evaluate(Circuits.Kind.SINGLE_PHASE, EnumSet.of(Conductor.NEUTRAL)));
        assertTrue(Circuits.missing(Circuits.Kind.SINGLE_PHASE, EnumSet.of(Conductor.LINE_1)).contains("neutral"));
    }

    @Test
    void threePhaseRunsReducedOnTwoLinesAndNeedsNoNeutral() {
        assertEquals(Circuits.Link.COMPLETE, Circuits.evaluate(Circuits.Kind.THREE_PHASE, EnumSet.of(Conductor.LINE_1, Conductor.LINE_2, Conductor.LINE_3)));
        assertEquals("delta", Circuits.connection(EnumSet.of(Conductor.LINE_1, Conductor.LINE_2, Conductor.LINE_3)));
        assertEquals("wye (star)", Circuits.connection(EnumSet.of(Conductor.LINE_1, Conductor.LINE_2, Conductor.LINE_3, Conductor.NEUTRAL)));
        assertEquals(Circuits.Link.REDUCED, Circuits.evaluate(Circuits.Kind.THREE_PHASE, EnumSet.of(Conductor.LINE_1, Conductor.LINE_3, Conductor.NEUTRAL)));
        assertTrue(Circuits.warning(Circuits.Kind.THREE_PHASE, EnumSet.of(Conductor.LINE_1, Conductor.LINE_3)).contains("L2"));
        assertEquals(Circuits.Link.PARTIAL, Circuits.evaluate(Circuits.Kind.THREE_PHASE, EnumSet.of(Conductor.LINE_1, Conductor.NEUTRAL)));
    }

    @Test
    void thicknessFollowsVoltageAndLimitsWiresPerBlock() {
        assertEquals(4, WireGauge.LOW.perBlock());
        assertEquals(2, WireGauge.MEDIUM.perBlock());
        assertEquals(1, WireGauge.HIGH.perBlock());
        assertEquals(WireGauge.LOW, WireGauge.forVoltage(240));
        assertEquals(WireGauge.MEDIUM, WireGauge.forVoltage(4000));
        assertEquals(WireGauge.HIGH, WireGauge.forVoltage(10000));
        assertFalse(WireGauge.LOW.stands(10000));
        assertTrue(WireGauge.LOW.material().maxAmps() < WireGauge.HIGH.material().maxAmps());
    }

    @Test
    void fourThinWiresOrTwoMediumOrOneHighFit() {
        WireLanes lanes = new WireLanes();
        for (Conductor conductor : new Conductor[] {Conductor.DC_POSITIVE, Conductor.DC_NEGATIVE, Conductor.LINE_1, Conductor.NEUTRAL}) {
            int lane = lanes.choose(WireGauge.LOW, -1);
            assertTrue(lanes.place(lane, new WireLanes.Wire(conductor, WireGauge.LOW)));
        }
        assertEquals(4, lanes.count());
        assertEquals(-1, lanes.choose(WireGauge.LOW, -1));

        WireLanes medium = new WireLanes();
        assertTrue(medium.place(medium.choose(WireGauge.MEDIUM, -1), new WireLanes.Wire(Conductor.LINE_1, WireGauge.MEDIUM)));
        assertTrue(medium.place(medium.choose(WireGauge.MEDIUM, -1), new WireLanes.Wire(Conductor.LINE_2, WireGauge.MEDIUM)));
        assertEquals(-1, medium.choose(WireGauge.LOW, -1));
        assertEquals(0, medium.ownerOf(1));
        assertEquals(2, medium.ownerOf(3));

        WireLanes high = new WireLanes();
        assertTrue(high.place(0, new WireLanes.Wire(Conductor.LINE_3, WireGauge.HIGH)));
        assertEquals(-1, high.choose(WireGauge.LOW, -1));
        assertFalse(new WireLanes().canPlace(WireGauge.MEDIUM, 1));
    }

    @Test
    void removingOneWireLeavesTheOthersAndCodesRoundTrip() {
        WireLanes lanes = new WireLanes();
        lanes.place(0, new WireLanes.Wire(Conductor.DC_POSITIVE, WireGauge.LOW));
        lanes.place(1, new WireLanes.Wire(Conductor.DC_NEGATIVE, WireGauge.LOW));
        lanes.place(2, new WireLanes.Wire(Conductor.LINE_2, WireGauge.MEDIUM));
        WireLanes copy = WireLanes.decode(lanes.encode());
        assertEquals(lanes, copy);
        assertEquals(Conductor.LINE_2, copy.remove(3).conductor());
        assertNull(copy.at(2));
        assertEquals(2, copy.count());
        assertEquals(1, copy.laneOf(Conductor.DC_NEGATIVE));
        assertEquals(3, copy.choose(WireGauge.LOW, 3));
    }

    @Test
    void preferredLaneWinsWhenFree() {
        WireLanes lanes = new WireLanes();
        assertEquals(2, lanes.choose(WireGauge.LOW, 2));
        assertEquals(2, lanes.choose(WireGauge.MEDIUM, 2));
        assertEquals(0, lanes.choose(WireGauge.MEDIUM, 1));
    }

    @Test
    void stepUpTapsChangeTheLineVoltage() {
        assertEquals(10000.0, NetworkSolver.steppedUpVoltage(1000.0, Taps.ratio(2)), 1e-9);
        assertEquals(5000.0, NetworkSolver.steppedUpVoltage(1000.0, Taps.ratio(1)), 1e-9);
        assertEquals(480.0, NetworkSolver.steppedUpVoltage(240.0, Taps.ratio(0)), 1e-9);
        assertEquals(NetworkSolver.steppedUpVoltage(240.0), NetworkSolver.steppedUpVoltage(240.0, 10), 1e-9);
        assertEquals(1, Taps.next("dc_dc_converter", 0));
        assertEquals(0, Taps.next("step_up_transformer", 2));
        assertEquals(120.0, Taps.dcVolts(Taps.DEFAULT_DC_DC), 1e-9);
    }

    @Test
    void lowerTapMeansMoreLineLoss() {
        var sources = java.util.List.of(new NetworkSolver.Source(CurrentKind.AC, 1000, 8000, 60));
        var loads = java.util.List.of(new NetworkSolver.Load("ac_induction_motor", CurrentKind.AC, 240, 400, 60));
        double high = NetworkSolver.solve(sources, loads, WireMaterial.HIGH_VOLTAGE, 200, new NetworkSolver.Transformers(true, true, 10)).lossWatts();
        double low = NetworkSolver.solve(sources, loads, WireMaterial.HIGH_VOLTAGE, 200, new NetworkSolver.Transformers(true, true, 2)).lossWatts();
        assertTrue(low > high);
    }

    @Test
    void configDefaultsMatchTheOldBehaviorAndScale() {
        assertEquals(12, Tier.AC_POWER.requiredLevel());
        assertEquals(3, Tuning.points(3));
        var sources = java.util.List.of(new NetworkSolver.Source(CurrentKind.DC, 120, 800, 60));
        var loads = java.util.List.of(new NetworkSolver.Load("dc_motor", CurrentKind.DC, 120, 200, 60));
        double normal = NetworkSolver.solve(sources, loads, WireMaterial.RUBBER_COPPER, 40).lossWatts();
        Tuning.set(new int[] {0, 2, 4, 30, 6}, 2.0, 0.5, 0.5);
        assertEquals(2, Tier.EARLY_DC.requiredLevel());
        assertEquals(30, Tier.MODERN.requiredLevel(), "a gate never drops below the tier before it");
        assertEquals(2, Tuning.points(3));
        assertEquals(1, Tuning.points(1));
        double doubled = NetworkSolver.solve(sources, loads, WireMaterial.RUBBER_COPPER, 40).lossWatts();
        assertTrue(doubled > normal * 1.8);
    }
}
