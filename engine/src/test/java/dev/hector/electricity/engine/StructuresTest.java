package dev.hector.electricity.engine;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructuresTest {
    private static final List<String> CONTROLLERS = List.of("steam_turbine", "diesel_generator", "gas_engine_generator",
            "modern_combustion_generator", "modern_gas_generator", "modern_wind_turbine");

    @Test
    void everyControllerHasAGuideAndTheCheckerLayout() {
        for (String controller : CONTROLLERS) {
            Structures.Guide guide = Structures.guideForController(controller);
            assertNotNull(guide, controller);
            assertTrue(Structures.isController(controller));
            assertEquals(guide.layout(), Structures.layout(controller), controller);
            assertFalse(Structures.layout(controller).isEmpty(), controller);
        }
        assertFalse(Structures.isController("steel_machine_casing"));
        assertTrue(Structures.layout("steel_machine_casing").isEmpty());
    }

    @Test
    void stepsPlaceEveryBlockExactlyOnce() {
        for (Structures.Guide guide : Structures.GUIDES) {
            Set<String> seen = new HashSet<>();
            int placed = 0;
            int lastY = Integer.MIN_VALUE;
            for (Structures.Step step : guide.steps()) {
                assertFalse(step.parts().isEmpty(), guide.id());
                for (Structures.Part part : step.parts()) {
                    assertTrue(seen.add(part.dx() + "," + part.dy() + "," + part.dz()), guide.id() + " places a spot twice");
                    assertTrue(guide.parts().contains(part), guide.id() + " step has a part the checker does not know");
                    assertTrue(part.dy() >= lastY, guide.id() + " builds downward");
                    placed++;
                }
                lastY = step.parts().stream().mapToInt(Structures.Part::dy).max().orElse(lastY);
            }
            assertEquals(guide.parts().size(), placed, guide.id());
            assertEquals(guide.layout().size() + 1, guide.parts().size(), guide.id());
            assertTrue(guide.parts().contains(new Structures.Part(0, 0, 0, guide.controllers().getFirst())), guide.id());
        }
    }

    @Test
    void billOfMaterialsMatchesTheLayout() {
        Structures.Guide steam = Structures.guide("steam_turbine");
        assertEquals(2, steam.billOfMaterials().get("boiler_firebox"));
        assertEquals(4, steam.billOfMaterials().get("steel_machine_casing"));
        assertEquals(3, steam.billOfMaterials().get("copper_coil_block"));
        assertEquals(2, steam.billOfMaterials().get("exhaust_stack"));
        assertEquals(1, steam.billOfMaterials().get("steam_turbine"));
        assertEquals(3, steam.width());
        assertEquals(2, steam.height());
        assertEquals(2, steam.depth());
        Structures.Guide wind = Structures.guide("modern_wind_turbine");
        assertEquals(5, wind.billOfMaterials().get("steel_tower_post"));
        assertEquals(2, wind.steps().size());
        assertEquals(6, wind.height());
        for (Structures.Guide guide : Structures.GUIDES) {
            int total = guide.billOfMaterials().values().stream().mapToInt(Integer::intValue).sum();
            assertEquals(guide.parts().size(), total, guide.id());
            for (String block : guide.billOfMaterials().keySet()) {
                assertFalse(Structures.role(block).isEmpty(), block + " has no label");
                assertNotNull(Structures.guideFor(block), block);
            }
        }
    }

    @Test
    void handbookPagesLinkToEveryGuide() {
        List<Handbook.Page> pages = Handbook.pages(0);
        for (Structures.Guide guide : Structures.GUIDES) {
            Handbook.Page page = pages.stream().filter(candidate -> candidate.structure().equals(guide.id())).findFirst().orElse(null);
            assertNotNull(page, guide.id());
            assertEquals("Multiblocks", page.section());
            assertEquals(Structures.diagram(guide), page.diagram());
        }
        assertTrue(pages.stream().anyMatch(page -> page.widget().equals("depths")));
        assertTrue(pages.stream().anyMatch(page -> page.widget().equals("progress")));
        assertEquals(Tier.values().length, pages.stream().filter(page -> page.widget().startsWith("recipes:")).count());
        assertEquals(List.of("FCF", "SKS", "EKE", "SKS"), Structures.diagram(Structures.guide("steam_turbine")));
    }
}
