package dev.hector.electricity.engine;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressionTest {
    @Test
    void everyBatteryAfterTheFirstRequiresThePreviousBattery() {
        BatterySpec previous = null;
        for (BatterySpec battery : Catalogs.BATTERIES) {
            if (previous == null) {
                assertEquals(null, battery.previousId());
            } else {
                assertEquals(previous.id(), battery.previousId());
                assertTrue(recipeUses(battery.id(), previous.id()), battery.id() + " recipe should use " + previous.id());
                assertTrue(battery.capacityWattHours() > previous.capacityWattHours());
            }
            previous = battery;
        }
        assertEquals(9, Catalogs.BATTERIES.size());
    }

    @Test
    void generatorFamiliesRequireThePreviousTier() {
        for (String family : List.of("steam", "wind", "solar", "gas", "combustion", "turbine")) {
            GeneratorSpec previous = null;
            for (GeneratorSpec generator : Catalogs.GENERATORS) {
                if (!generator.family().equals(family)) {
                    continue;
                }
                if (previous != null) {
                    assertEquals(previous.id(), generator.previousId(), generator.id());
                    assertTrue(recipeUses(generator.id(), previous.id()), generator.id() + " should require " + previous.id());
                    assertTrue(generator.watts() > previous.watts());
                }
                previous = generator;
            }
            assertNotNull(previous, family);
        }
    }

    @Test
    void handbookListsTrainingMineralsRecipesAndCapacities() {
        List<Handbook.Page> pages = Handbook.pages(0);
        String all = pages.stream().flatMap(page -> page.lines().stream()).reduce("", (a, b) -> a + "\n" + b);
        assertTrue(all.contains("DC, direct current"));
        assertTrue(all.contains("AC, alternating current"));
        assertTrue(all.contains("Voltage is the push"));
        assertTrue(all.contains("Current is how much"));
        assertTrue(all.contains("Resistance holds"));
        assertTrue(all.contains("Y -32 to Y 48"));
        assertTrue(all.contains("2000 Wh"));
        assertTrue(all.contains("voltaite_ingot"));
        assertTrue(all.contains("ore crusher"));
        assertTrue(all.contains("engineer's hammer"));
        assertTrue(all.contains("Steam Turbine multiblock, 3 by 2 by 2"));
        assertTrue(all.contains("DC needs two wires: red positive (+) and black negative (-)"));
        assertTrue(all.contains("Single-phase AC needs a line"));
        assertTrue(all.contains("Three-phase AC needs L1, L2, and L3"));
        assertTrue(all.contains("Four wires fit in one block"));
        for (String conductor : new String[] {"dc_positive", "dc_negative", "ac_line_1", "ac_line_2", "ac_line_3", "ac_neutral"}) {
            for (String gauge : new String[] {"lv", "mv", "hv"}) {
                String id = conductor + "_wire_" + gauge;
                assertTrue(RecipeCatalog.RECIPES.stream().anyMatch(recipe -> recipe.resultId().equals(id)), id);
            }
        }
        for (String machine : new String[] {"phase_converter", "isolation_transformer", "dc_dc_converter", "rectifier", "inverter", "step_up_transformer"}) {
            assertTrue(RecipeCatalog.RECIPES.stream().anyMatch(recipe -> recipe.resultId().equals(machine)), machine);
        }
        assertTrue(RecipeCatalog.RECIPES.stream().noneMatch(recipe -> recipe.resultId().equals("dc_cable")), "legacy cables are no longer made");
        assertTrue(RecipeCatalog.RECIPES.stream().noneMatch(recipe -> recipe.resultId().equals("copper_wire_block")));
        assertTrue(pages.stream().anyMatch(page -> page.section().equals("Multiblocks") && !page.diagram().isEmpty()));
        assertTrue(RecipeCatalog.RECIPES.stream().anyMatch(recipe -> recipe.id().equals("electrician_handbook")
                && recipe.ingredients().stream().noneMatch(ingredient -> ingredient.id().equals("copper_wire"))));
        assertTrue(pages.stream().anyMatch(page -> page.title().contains("Where to find minerals")));
    }

    @Test
    void alternateRecipesCostMore() {
        RecipeSpec voltaite = RecipeCatalog.RECIPES.stream().filter(r -> r.id().equals("voltaite_plate")).findFirst().orElseThrow();
        RecipeSpec alternate = RecipeCatalog.RECIPES.stream().filter(r -> r.id().equals("voltaite_plate_alternate")).findFirst().orElseThrow();
        assertEquals(2, voltaite.resultCount());
        assertEquals(1, alternate.resultCount());
        assertTrue(alternate.alternate());
    }

    @Test
    void nuclearStaysOffWithoutAnotherMod() {
        assertFalse(NuclearCompat.enabled(List.of("fabric", "minecraft"), false));
        assertTrue(NuclearCompat.enabled(List.of("mekanism"), false));
        assertTrue(NuclearCompat.enabled(List.of(), true));
    }

    @Test
    void tierLevelsMatchTheDesign() {
        assertEquals(0, Tier.FIRST_SOURCES.requiredLevel());
        assertEquals(5, Tier.EARLY_DC.requiredLevel());
        assertEquals(12, Tier.AC_POWER.requiredLevel());
        assertEquals(20, Tier.CONVERSION.requiredLevel());
        assertEquals(30, Tier.MODERN.requiredLevel());
        assertFalse(ElectricityLevel.canUse(Tier.EARLY_DC, 4));
        assertTrue(ElectricityLevel.canUse(Tier.EARLY_DC, 5));
    }

    @Test
    void voltaiteDepthsMatchTheDesign() {
        Mineral ore = Catalogs.MINERALS.getFirst();
        assertEquals(-32, ore.minY());
        assertEquals(48, ore.maxY());
        assertEquals(0, ore.peakMinY());
        assertEquals(16, ore.peakMaxY());
    }

    private static boolean recipeUses(String resultId, String ingredientId) {
        return RecipeCatalog.RECIPES.stream()
                .filter(recipe -> recipe.resultId().equals(resultId) && !recipe.alternate())
                .anyMatch(recipe -> recipe.ingredients().stream().anyMatch(ingredient -> ingredient.id().equals(ingredientId)));
    }

    @Test
    void everyCatalogMachineHasARecipe() {
        Set<String> results = new HashSet<>();
        RecipeCatalog.RECIPES.forEach(recipe -> results.add(recipe.resultId()));
        for (BatterySpec battery : Catalogs.BATTERIES) {
            assertTrue(results.contains(battery.id()), battery.id());
        }
        for (GeneratorSpec generator : Catalogs.GENERATORS) {
            assertTrue(results.contains(generator.id()), generator.id());
        }
    }
}
