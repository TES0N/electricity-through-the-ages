package dev.hector.electricity.engine;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElectricityMathTest {
    @Test
    void powerIsVoltageTimesCurrent() {
        assertEquals(1200.0, ElectricityMath.powerWatts(120.0, 10.0));
    }

    @Test
    void longerWireLosesMoreVoltage() {
        double shortDrop = ElectricityMath.voltageDrop(10.0, ElectricityMath.resistanceOhms(0.05, 4));
        double longDrop = ElectricityMath.voltageDrop(10.0, ElectricityMath.resistanceOhms(0.05, 40));
        assertTrue(longDrop > shortDrop);
        assertEquals(20.0, longDrop);
    }

    @Test
    void raisingVoltageLowersLossForTheSamePower() {
        double lowVoltageCurrent = ElectricityMath.currentForPower(2400.0, 120.0);
        double highVoltageCurrent = ElectricityMath.currentForPower(2400.0, 1200.0);
        double resistance = ElectricityMath.resistanceOhms(WireMaterial.BARE_COPPER.ohmsPerBlock(), 40);
        assertTrue(ElectricityMath.wireLossWatts(highVoltageCurrent, resistance)
                < ElectricityMath.wireLossWatts(lowVoltageCurrent, resistance));
    }

    @Test
    void dcMachineRejectsAc() {
        LoadStatus status = ElectricityMath.evaluateLoad(CurrentKind.DC, CurrentKind.AC, 120, 120, 60, 60);
        assertEquals(LoadStatus.WRONG_CURRENT, status);
    }

    @Test
    void lowVoltageSlowsTheMachine() {
        LoadStatus status = ElectricityMath.evaluateLoad(CurrentKind.DC, CurrentKind.DC, 120, 80, 60, 60);
        assertEquals(LoadStatus.LOW_VOLTAGE, status);
        assertTrue(status.speedFactor(80, 120) < 1.0);
    }

    @Test
    void converterLosesPower() {
        assertEquals(920.0, ElectricityMath.afterLoss(1000.0, ElectricityMath.CONVERTER_LOSS), 0.001);
    }

    @Test
    void networkDeliversLessVoltageOverDistance() {
        NetworkSolver.Solution near = NetworkSolver.solve(
                List.of(new NetworkSolver.Source(CurrentKind.DC, 120, 800, 60)),
                List.of(new NetworkSolver.Load("lamp", CurrentKind.DC, 120, 100, 60)),
                WireMaterial.BARE_COPPER,
                2
        );
        NetworkSolver.Solution far = NetworkSolver.solve(
                List.of(new NetworkSolver.Source(CurrentKind.DC, 120, 800, 60)),
                List.of(new NetworkSolver.Load("lamp", CurrentKind.DC, 120, 100, 60)),
                WireMaterial.BARE_COPPER,
                48
        );
        assertTrue(far.deliveredVoltage() < near.deliveredVoltage());
        assertTrue(far.lossWatts() > near.lossWatts());
    }

    @Test
    void transformersRaiseAcVoltageAndCutLongDistanceLoss() {
        NetworkSolver.Source alternator = new NetworkSolver.Source(CurrentKind.AC, 240, 4000, 60);
        NetworkSolver.Load motor = new NetworkSolver.Load("motor", CurrentKind.AC, 240, 1200, 60);
        NetworkSolver.Solution plain = NetworkSolver.solve(
                List.of(alternator),
                List.of(motor),
                WireMaterial.BARE_COPPER,
                220
        );
        NetworkSolver.Solution transformed = NetworkSolver.solve(
                List.of(alternator),
                List.of(motor),
                WireMaterial.BARE_COPPER,
                220,
                new NetworkSolver.Transformers(true, true)
        );
        assertEquals(2400.0, transformed.transmissionVoltage(), 0.001);
        assertTrue(transformed.lossWatts() < plain.lossWatts());
        assertTrue(transformed.loads().getFirst().deliveredWatts() > plain.loads().getFirst().deliveredWatts());
        assertEquals(LoadStatus.RUNNING, transformed.loads().getFirst().status());
        assertTrue(transformed.loads().getFirst().deliveredVoltage() < 300.0);
    }

    @Test
    void aStepUpTransformerAloneLeavesHighVoltageOnTheLoad() {
        NetworkSolver.Solution solution = NetworkSolver.solve(
                List.of(new NetworkSolver.Source(CurrentKind.AC, 240, 2000, 60)),
                List.of(new NetworkSolver.Load("motor", CurrentKind.AC, 240, 400, 60)),
                WireMaterial.INSULATED_COPPER,
                4,
                new NetworkSolver.Transformers(true, false)
        );
        assertEquals(LoadStatus.OVERVOLTAGE, solution.loads().getFirst().status());
        assertTrue(solution.transmissionVoltage() > 1000.0);
    }

    @Test
    void aStepDownTransformerLowersAcVoltage() {
        NetworkSolver.Solution solution = NetworkSolver.solve(
                List.of(new NetworkSolver.Source(CurrentKind.AC, 240, 2000, 60)),
                List.of(new NetworkSolver.Load("motor", CurrentKind.AC, 240, 400, 60)),
                WireMaterial.INSULATED_COPPER,
                2,
                new NetworkSolver.Transformers(false, true)
        );
        assertEquals(120.0, solution.loads().getFirst().deliveredVoltage(), 2.0);
        assertTrue(solution.loads().getFirst().deliveredVoltage() < 200.0);
        assertTrue(solution.loads().getFirst().status() != LoadStatus.RUNNING);
    }

    @Test
    void transformersDoNotChangeDc() {
        NetworkSolver.Solution plain = NetworkSolver.solve(
                List.of(new NetworkSolver.Source(CurrentKind.DC, 120, 800, 60)),
                List.of(new NetworkSolver.Load("lamp", CurrentKind.DC, 120, 100, 60)),
                WireMaterial.BARE_COPPER,
                8
        );
        NetworkSolver.Solution transformed = NetworkSolver.solve(
                List.of(new NetworkSolver.Source(CurrentKind.DC, 120, 800, 60)),
                List.of(new NetworkSolver.Load("lamp", CurrentKind.DC, 120, 100, 60)),
                WireMaterial.BARE_COPPER,
                8,
                new NetworkSolver.Transformers(true, true)
        );
        assertEquals(plain.deliveredVoltage(), transformed.deliveredVoltage(), 0.001);
        assertEquals(plain.transmissionVoltage(), transformed.transmissionVoltage(), 0.001);
        assertEquals(LoadStatus.RUNNING, transformed.loads().getFirst().status());
    }

    @Test
    void aConvertedDcSourceCanRunADcLoadBesideAc() {
        NetworkSolver.Solution solution = NetworkSolver.solve(
                List.of(
                        new NetworkSolver.Source(CurrentKind.AC, 120, 800, 60),
                        new NetworkSolver.Source(CurrentKind.DC, 120, 736, 60)
                ),
                List.of(new NetworkSolver.Load("lamp", CurrentKind.DC, 120, 100, 60)),
                WireMaterial.INSULATED_COPPER,
                2
        );
        assertEquals(LoadStatus.RUNNING, solution.loads().getFirst().status());
    }
}
