package dev.hector.electricity.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MachineWorkTest {
    @Test
    void takesNoMoreThanWaitsOrFitsInOneBatch() {
        assertEquals(3, MachineWork.amount(3, 8, 64, 1));
        assertEquals(8, MachineWork.amount(64, 8, 64, 1));
    }

    @Test
    void neverMakesMoreThanTheOutputSlotHolds() {
        assertEquals(2, MachineWork.amount(32, 32, 5, 2));
        assertEquals(0, MachineWork.amount(32, 32, 1, 2));
        assertEquals(0, MachineWork.amount(32, 32, 0, 1));
    }
}
