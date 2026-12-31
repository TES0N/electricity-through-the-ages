package dev.hector.electricity.test;

import com.mojang.authlib.GameProfile;
import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.block.StationBlock;
import dev.hector.electricity.craft.StationCrafting;
import dev.hector.electricity.engine.BatterySpec;
import dev.hector.electricity.engine.Catalogs;
import dev.hector.electricity.engine.GeneratorSpec;
import dev.hector.electricity.engine.Handbook;
import dev.hector.electricity.engine.RecipeCatalog;
import dev.hector.electricity.engine.RecipeSpec;
import dev.hector.electricity.menu.StationMenu;
import dev.hector.electricity.nuclear.NuclearState;
import dev.hector.electricity.progress.ElectricProgress;
import dev.hector.electricity.registry.ModContent;
import dev.hector.electricity.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Runs when electricity-e2e.flag is present in the server directory.
 * Exercises crafting screens, transformers, the handbook, progression, and nuclear compatibility.
 */
public final class EndToEndProbe {
    private static boolean started;
    private static int ticks;
    private static MinecraftServer server;

    private EndToEndProbe() {
    }

    public static void onStarted(MinecraftServer startedServer) {
        if (!Files.exists(startedServer.getServerDirectory().resolve("electricity-e2e.flag"))) {
            return;
        }
        server = startedServer;
        started = true;
        ticks = 0;
    }

    public static void onTick(MinecraftServer ticking) {
        if (!started || server != ticking) {
            return;
        }
        ticks++;
        if (ticks == 19) {
            // A world that already ran this probe (an upgraded test world) still has its old test builds.
            clearProbeArea(server.overworld());
        }
        if (ticks == 20) {
            HopperProbe.build(server);
        }
        // Hoppers need real ticks to move items.
        if (ticks < 20 + HopperProbe.TICKS) {
            return;
        }
        // The energy checks run one network cycle, which starts on every tenth game tick.
        if (server.overworld().getGameTime() % 10 != 0) {
            return;
        }
        started = false;
        List<String> lines = new ArrayList<>();
        boolean ok = true;
        try {
            ok &= HopperProbe.check(server, lines);
            ok &= checkOldWorld(lines);
            ok &= checkHandbook(lines);
            ok &= checkProgression(lines);
            ok &= checkNuclearFlag(lines);
            ok &= playCrafting(lines);
            ok &= checkHandbookLevelSync(lines);
            ok &= playTransformers(lines);
            ok &= playCables(lines);
            ok &= WiringProbe.check(server, lines);
            ok &= playNuclearMachines(lines);
            ok &= playMultiblocks(lines);
            ok &= checkBuildGuides(lines);
            ok &= EnergyProbe.check(server, lines);
            ok &= checkSurvivalLoop(lines);
        } catch (Throwable error) {
            ok = false;
            lines.add("FAIL exception: " + error);
            error.printStackTrace();
        }
        lines.add(ok ? "RESULT PASS" : "RESULT FAIL");
        try {
            Files.write(server.getServerDirectory().resolve("electricity-e2e-report.txt"), lines, StandardCharsets.UTF_8);
        } catch (Exception writeError) {
            writeError.printStackTrace();
        }
        server.halt(false);
    }

    /**
     * A world saved by an older version that already ran this probe still has its test builds, with switches,
     * hoppers, and fuel left as they were. Clear them first, but keep the old-world fixture at Y 80.
     */
    private static void clearProbeArea(ServerLevel level) {
        net.minecraft.world.level.block.state.BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -4; x <= 90; x++) {
            for (int z = -4; z <= 215; z++) {
                level.getChunk(x >> 4, z >> 4);
                for (int y = 80; y <= 110; y++) {
                    if (y == 80 && x >= 0 && x <= 3 && z >= 0 && z <= 4) {
                        continue;
                    }
                    // The crusher the previous-world check reads.
                    if (x == 5 && y == 92 && z == 4) {
                        continue;
                    }
                    pos.set(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, air, 2);
                    }
                }
            }
        }
        // The long regulator line runs out to x 302.
        for (int x = 91; x <= 310; x++) {
            for (int z = 44; z <= 52; z++) {
                level.getChunk(x >> 4, z >> 4);
                for (int y = 92; y <= 96; y++) {
                    pos.set(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, air, 2);
                    }
                }
            }
        }
        for (int x = 190; x <= 210; x++) {
            for (int z = 190; z <= 210; z++) {
                level.getChunk(x >> 4, z >> 4);
                for (int y = 85; y <= 100; y++) {
                    pos.set(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, air, 2);
                    }
                }
            }
        }
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "kill @e[type=item]");
    }

    private static boolean checkHandbook(List<String> lines) {
        List<Handbook.Page> pages = Handbook.pages(0);
        String all = pages.stream().flatMap(page -> page.lines().stream()).reduce("", (a, b) -> a + "\n" + b);
        boolean ok = all.contains("DC, direct current")
                && all.contains("AC, alternating current")
                && all.contains("Voltage is the push")
                && all.contains("Current is how much")
                && all.contains("Resistance holds")
                && all.contains("Y -32 to Y 48")
                && all.contains("Y -59 to Y 0")
                && all.contains("40 Wh")
                && all.contains("2000 Wh")
                && all.contains("60000 Wh")
                && all.contains("voltaite_ingot")
                && all.contains("copper_plate")
                && all.contains("ore crusher")
                && all.contains("engineer's hammer")
                && all.contains("Steam Turbine multiblock, 3 by 2 by 2")
                && all.contains("five Steel Tower Posts")
                && all.contains("red positive (+) and black negative (-)")
                && all.contains("Single-phase AC needs a line")
                && all.contains("Three-phase AC needs L1, L2, and L3")
                && all.contains("Four wires fit in one block")
                && all.contains("rectifier");
        lines.add((ok ? "PASS" : "FAIL") + " handbook pages=" + pages.size()
                + " materials, training, mineral Y levels, and battery capacities");
        for (Handbook.Page page : pages) {
            lines.add("HANDBOOK " + page.title());
            lines.addAll(page.lines());
        }
        return ok;
    }

    private static boolean checkHandbookLevelSync(List<String> lines) {
        ServerPlayer player = mockPlayer(server.overworld());
        ElectricProgress.add(server.overworld(), player, 100, "e2e-handbook-level");
        int real = ElectricProgress.level(player);
        String shown = Handbook.pages(real).getFirst().lines().getFirst();
        boolean text = real > 0 && shown.equals("Electricity level: " + real);
        boolean packet = false;
        try {
            var payload = new dev.hector.electricity.network.ElectricityLevelPayload(real);
            var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), server.registryAccess());
            dev.hector.electricity.network.ElectricityLevelPayload.CODEC.encode(buffer, payload);
            var decoded = dev.hector.electricity.network.ElectricityLevelPayload.CODEC.decode(buffer);
            packet = decoded.level() == real;
            buffer.release();
        } catch (Throwable error) {
            lines.add("FAIL handbook packet: " + error);
        }
        boolean ok = text && packet;
        lines.add((ok ? "PASS" : "FAIL") + " handbook level sync real=" + real + " text=" + shown + " packet=" + packet);
        return ok;
    }

    private static boolean checkProgression(List<String> lines) {
        boolean ok = Catalogs.BATTERIES.size() == 9;
        BatterySpec previous = null;
        for (BatterySpec battery : Catalogs.BATTERIES) {
            if (previous != null) {
                ok &= previous.id().equals(battery.previousId());
                ok &= recipeUses(battery.id(), previous.id());
                ok &= battery.capacityWattHours() > previous.capacityWattHours();
            }
            lines.add("BATTERY " + battery.capacityLine());
            previous = battery;
        }
        for (String family : List.of("steam", "wind", "solar", "gas", "combustion", "turbine")) {
            GeneratorSpec prior = null;
            for (GeneratorSpec generator : Catalogs.GENERATORS) {
                if (!generator.family().equals(family)) {
                    continue;
                }
                if (prior != null) {
                    ok &= prior.id().equals(generator.previousId());
                    ok &= recipeUses(generator.id(), prior.id());
                }
                lines.add("GENERATOR " + generator.outputLine());
                prior = generator;
            }
            ok &= prior != null;
        }
        RecipeSpec combustion = RecipeCatalog.RECIPES.stream().filter(recipe -> recipe.id().equals("early_combustion_generator")).findFirst().orElse(null);
        ok &= combustion != null && combustion.ingredients().stream().anyMatch(ingredient -> ingredient.id().equals("early_gas_generator"));
        lines.add((ok ? "PASS" : "FAIL") + " battery and generator progression");
        return ok;
    }

    private static boolean checkNuclearFlag(List<String> lines) {
        boolean expectOn = Files.exists(server.getServerDirectory().resolve("electricity-e2e-nuclear.flag"));
        boolean enabled = NuclearState.enabled();
        boolean reactorVisible = StationCrafting.visible(server.overworld(), "Modern Electrical Station").stream()
                .anyMatch(recipe -> recipe.resultId().equals("nuclear_reactor"));
        boolean ok = enabled == expectOn && reactorVisible == expectOn;
        lines.add((ok ? "PASS" : "FAIL") + " nuclear enabled=" + enabled + " expected=" + expectOn + " reactorVisible=" + reactorVisible);
        return ok;
    }

    private static boolean playCrafting(List<String> lines) {
        ServerLevel level = server.overworld();
        ServerPlayer player = mockPlayer(level);
        BlockPos stationPos = new BlockPos(0, 80, 0);
        level.setBlock(stationPos, ModContent.BLOCKS.get("voltaic_bench").defaultBlockState(), 3, 0);
        player.setPos(0.5, 80, 0.5);

        boolean opened = false;
        try {
            var openedId = player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (containerId, inventory, opener) -> new StationMenu(
                            ModMenus.MENUS.get("voltaic_bench"),
                            containerId,
                            inventory,
                            "Voltaic Bench",
                            ModContent.tierOf("voltaic_bench"),
                            "voltaic_bench",
                            ContainerLevelAccess.create(level, stationPos)
                    ),
                    net.minecraft.network.chat.Component.literal("Voltaic Bench")
            ));
            opened = openedId.isPresent() && player.containerMenu instanceof StationMenu;
        } catch (Throwable error) {
            lines.add("NOTE openMenu without a client connection: " + error.getClass().getSimpleName() + " " + error.getMessage());
        }

        StationMenu menu = new StationMenu(
                ModMenus.MENUS.get("voltaic_bench"),
                1,
                player.getInventory(),
                "Voltaic Bench",
                ModContent.tierOf("voltaic_bench"),
                "voltaic_bench",
                ContainerLevelAccess.create(level, stationPos)
        );
        int copperIndex = indexOf(menu.recipes(), "copper_plate");
        menu.selectRecipe(copperIndex);
        player.getInventory().add(new ItemStack(Items.COPPER_INGOT, 1));
        boolean craftedPlate = menu.clickMenuButton(player, StationMenu.BUTTON_CRAFT);
        boolean hasPlate = count(player, ModContent.ITEMS.get("copper_plate")) >= 2;

        int galvanicIndex = indexOf(menu.recipes(), "galvanic_cell");
        menu.selectRecipe(galvanicIndex);
        boolean blockedWithoutPile = !menu.clickMenuButton(player, StationMenu.BUTTON_CRAFT);

        give(player, "voltaic_pile", 1);
        give(player, "copper_plate", 1);
        give(player, "voltaite_plate", 1);
        player.getInventory().add(new ItemStack(Items.GLASS, 1));
        boolean craftedCell = menu.clickMenuButton(player, StationMenu.BUTTON_CRAFT);
        boolean hasCell = count(player, ModContent.ITEMS.get("galvanic_cell")) >= 1;

        int dynamoIndex = indexOf(menu.recipes(), "dynamo_workbench");
        boolean levelBlocked = true;
        if (dynamoIndex >= 0) {
            menu.selectRecipe(dynamoIndex);
            give(player, "voltaic_bench", 1);
            give(player, "copper_coil", 2);
            give(player, "iron_plate", 2);
            give(player, "voltaite_plate", 1);
            levelBlocked = !StationCrafting.craft(level, player, menu.recipes().get(dynamoIndex));
        }
        ElectricProgress.add(level, player, 100, "e2e-level");
        boolean levelReady = ElectricProgress.level(player) >= 5;

        BlockPos pilePos = new BlockPos(2, 80, 0);
        level.setBlock(pilePos, ModContent.BLOCKS.get("lead_acid_battery").defaultBlockState(), 3, 0);
        ElectricalBlockEntity battery = (ElectricalBlockEntity) level.getBlockEntity(pilePos);
        if (battery != null) {
            battery.solveNow(level);
        }
        String batteryStatus = battery == null ? "" : battery.statusLine();
        boolean capacityShown = batteryStatus.contains("2000 Wh");

        boolean stationIsScreen = level.getBlockState(stationPos).getBlock() instanceof StationBlock;
        boolean ok = craftedPlate && hasPlate && blockedWithoutPile && craftedCell && hasCell && levelBlocked && levelReady && capacityShown && stationIsScreen;
        lines.add((ok ? "PASS" : "FAIL") + " crafting screen path opened=" + opened
                + " plate=" + craftedPlate + "/" + hasPlate
                + " galvanicBlocked=" + blockedWithoutPile
                + " galvanicCrafted=" + craftedCell
                + " levelBlocked=" + levelBlocked
                + " level=" + ElectricProgress.level(player)
                + " battery=" + batteryStatus);
        return ok;
    }

    private static boolean playTransformers(List<String> lines) {
        ServerLevel level = server.overworld();
        LineResult plain = runLine(level, new BlockPos(0, 90, 16), false);
        LineResult transformed = runLine(level, new BlockPos(0, 90, 32), true);
        boolean ok = transformed.voltage() > plain.voltage() + 20
                && transformed.status().contains("Running");
        lines.add((ok ? "PASS" : "FAIL") + " transformers plain=" + plain.status() + " transformed=" + transformed.status());
        ElectricalBlockEntity stepUp = (ElectricalBlockEntity) level.getBlockEntity(new BlockPos(111, 90, 32));
        if (stepUp != null) {
            lines.add("TRANSFORMER " + stepUp.statusLine());
            ok &= stepUp.statusLine().contains("line 2400 V") || stepUp.statusLine().contains("2400");
        }
        return ok;
    }

    private record LineResult(String status, double voltage, double watts) {
    }

    private static LineResult runLine(ServerLevel level, BlockPos start, boolean transformers) {
        place(level, start, "alternator");
        ElectricalBlockEntity alternator = (ElectricalBlockEntity) level.getBlockEntity(start);
        if (alternator != null) {
            alternator.addFuel(400);
        }
        int x = 1;
        int wireEnd = transformers ? 110 : 222;
        for (; x <= wireEnd; x++) {
            place(level, start.offset(x, 0, 0), "ac_three_phase_cable");
        }
        if (transformers) {
            place(level, start.offset(111, 0, 0), "step_up_transformer");
            for (int i = 112; i <= 221; i++) {
                place(level, start.offset(i, 0, 0), "ac_three_phase_cable");
            }
            place(level, start.offset(222, 0, 0), "step_down_transformer");
            place(level, start.offset(223, 0, 0), "ac_induction_motor");
            place(level, start.offset(223, 1, 0), "ac_induction_motor");
            place(level, start.offset(223, 0, 1), "ac_induction_motor");
        } else {
            place(level, start.offset(223, 0, 0), "ac_induction_motor");
            place(level, start.offset(223, 1, 0), "ac_induction_motor");
            place(level, start.offset(223, 0, 1), "ac_induction_motor");
        }
        refreshCables(level, start, 223);
        ElectricalBlockEntity motor = (ElectricalBlockEntity) level.getBlockEntity(start.offset(223, 0, 0));
        if (alternator != null) {
            alternator.solveNow(level);
        }
        if (motor == null) {
            return new LineResult("missing motor", 0, 0);
        }
        String status = motor.status();
        return new LineResult(motor.statusLine(), numberBefore(status, " V"), numberBefore(status, " W"));
    }

    private static double numberBefore(String status, String unit) {
        int unitAt = status.indexOf(unit);
        if (unitAt < 0) {
            return 0;
        }
        int start = unitAt - 1;
        while (start >= 0 && (Character.isDigit(status.charAt(start)) || status.charAt(start) == '.')) {
            start--;
        }
        try {
            return Double.parseDouble(status.substring(start + 1, unitAt));
        } catch (RuntimeException ignored) {
            return 0;
        }
    }

    static ServerPlayer mockPlayer(ServerLevel level) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "EtaTester"),
                false
        );
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        net.minecraft.network.Connection connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    private static boolean checkOldWorld(List<String> lines) {
        if (!Files.exists(server.getServerDirectory().resolve("electricity-old-world.flag"))) {
            lines.add("PASS old world check skipped");
            return true;
        }
        ServerLevel level = server.overworld();
        BlockPos dc = new BlockPos(1, 80, 0);
        BlockPos hv = new BlockPos(1, 80, 4);
        level.setChunkForced(0, 0, true);
        level.getChunk(0, 0);
        // Give cable ticks time to migrate blocks saved by 0.3.0.
        for (int i = 0; i < 4; i++) {
            if (level.getBlockEntity(dc) instanceof ElectricalBlockEntity cable) {
                cable.solveNow(level);
            }
        }
        dev.hector.electricity.cable.CableMigration.migrateIfLegacy(level, dc);
        dev.hector.electricity.cable.CableMigration.migrateIfLegacy(level, hv);
        BlockPos dc2 = new BlockPos(2, 80, 0);
        BlockPos hv2 = new BlockPos(2, 80, 4);
        boolean dcOk = level.getBlockState(dc).is(ModContent.BLOCKS.get("dc_cable"))
                && level.getBlockState(dc2).is(ModContent.BLOCKS.get("dc_cable"));
        boolean hvOk = level.getBlockState(hv).is(ModContent.BLOCKS.get("ac_three_phase_cable"))
                && level.getBlockState(hv2).is(ModContent.BLOCKS.get("ac_three_phase_cable"));
        boolean machines = level.getBlockState(new BlockPos(0, 80, 0)).is(ModContent.BLOCKS.get("voltaic_pile"))
                && level.getBlockState(new BlockPos(3, 80, 0)).is(ModContent.BLOCKS.get("arc_lamp"))
                && level.getBlockState(new BlockPos(0, 80, 4)).is(ModContent.BLOCKS.get("alternator"))
                && level.getBlockState(new BlockPos(3, 80, 4)).is(ModContent.BLOCKS.get("ac_induction_motor"));
        boolean ok = dcOk && hvOk && machines;
        lines.add((ok ? "PASS" : "FAIL") + " old world dc=" + level.getBlockState(dc) + " dc2=" + level.getBlockState(dc2)
                + " hv=" + level.getBlockState(hv) + " hv2=" + level.getBlockState(hv2)
                + " pile=" + level.getBlockState(new BlockPos(0, 80, 0))
                + " lamp=" + level.getBlockState(new BlockPos(3, 80, 0)));
        return ok;
    }

    private static boolean playNuclearMachines(List<String> lines) {
        ServerLevel level = server.overworld();
        BlockPos turbinePos = new BlockPos(8, 100, 8);
        BlockPos reactorPos = new BlockPos(8, 100, 7);
        dev.hector.electricity.multiblock.Multiblocks.assemble(level, turbinePos, "steam_turbine");
        place(level, reactorPos, "nuclear_reactor");
        ElectricalBlockEntity reactor = (ElectricalBlockEntity) level.getBlockEntity(reactorPos);
        ElectricalBlockEntity turbine = (ElectricalBlockEntity) level.getBlockEntity(turbinePos);
        if (reactor != null) {
            reactor.insertRod();
        }
        if (turbine != null) {
            turbine.solveNow(level);
        }
        String status = turbine == null ? "" : turbine.statusLine();
        boolean expectOn = NuclearState.enabled();
        boolean ok = expectOn ? status.contains("line") && status.contains("AC") : !status.contains("AC ");
        lines.add((ok ? "PASS" : "FAIL") + " nuclear turbine status=" + status + " enabled=" + expectOn);
        return ok;
    }

    /**
     * Builds every multiblock block by block in the order its 3D handbook guide shows, for every controller, and checks
     * that the structure checker accepts it only once the last block is placed and rejects it when any one block is missing.
     */
    private static boolean checkBuildGuides(List<String> lines) {
        ServerLevel level = server.overworld();
        boolean all = true;
        int column = 0;
        for (dev.hector.electricity.engine.Structures.Guide guide : dev.hector.electricity.engine.Structures.GUIDES) {
            for (String controllerId : guide.controllers()) {
                BlockPos origin = new BlockPos(80 + column * 8, 120, 80);
                column++;
                boolean earlyForm = false;
                boolean controllerPlaced = false;
                int placed = 0;
                int total = 0;
                for (dev.hector.electricity.engine.Structures.Step step : guide.steps()) {
                    total += step.parts().size();
                }
                for (dev.hector.electricity.engine.Structures.Step step : guide.steps()) {
                    for (dev.hector.electricity.engine.Structures.Part part : step.parts()) {
                        String id = part.dx() == 0 && part.dy() == 0 && part.dz() == 0 ? controllerId : part.blockId();
                        level.setBlock(origin.offset(part.dx(), part.dy(), part.dz()), ModContent.BLOCKS.get(id).defaultBlockState(), 3, 0);
                        placed++;
                        controllerPlaced |= id.equals(controllerId);
                        // The checker runs from the controller, so an early form only counts once the controller is down.
                        if (controllerPlaced && placed < total && dev.hector.electricity.multiblock.Multiblocks.isFormed(level, origin, controllerId)) {
                            earlyForm = true;
                        }
                    }
                }
                boolean formed = dev.hector.electricity.multiblock.Multiblocks.isFormed(level, origin, controllerId);
                boolean eachNeeded = true;
                for (dev.hector.electricity.engine.Structures.Part part : guide.layout()) {
                    BlockPos spot = origin.offset(part.dx(), part.dy(), part.dz());
                    var kept = level.getBlockState(spot);
                    level.setBlock(spot, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3, 0);
                    eachNeeded &= !dev.hector.electricity.multiblock.Multiblocks.isFormed(level, origin, controllerId);
                    level.setBlock(spot, kept, 3, 0);
                }
                boolean ok = formed && !earlyForm && eachNeeded;
                all &= ok;
                lines.add((ok ? "PASS" : "FAIL") + " build guide " + guide.id() + " with " + controllerId + ": " + total
                        + " blocks in " + guide.steps().size() + " steps, formed=" + formed + " early=" + earlyForm + " everyBlockNeeded=" + eachNeeded);
                for (dev.hector.electricity.engine.Structures.Part part : guide.parts()) {
                    level.setBlock(origin.offset(part.dx(), part.dy(), part.dz()), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3, 0);
                }
            }
        }
        return all;
    }

    private static boolean playMultiblocks(List<String> lines) {
        ServerLevel level = server.overworld();
        BlockPos loose = new BlockPos(16, 100, 8);
        place(level, loose, "steam_turbine");
        ElectricalBlockEntity looseTurbine = (ElectricalBlockEntity) level.getBlockEntity(loose);
        if (looseTurbine != null) {
            looseTurbine.addFuel(400);
            looseTurbine.solveNow(level);
        }
        boolean looseIdle = looseTurbine != null
                && !dev.hector.electricity.multiblock.Multiblocks.isFormed(level, loose, "steam_turbine")
                && !level.getBlockState(loose).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);
        lines.add((looseIdle ? "PASS" : "FAIL") + " unassembled steam turbine status=" + (looseTurbine == null ? "missing" : looseTurbine.statusLine()));

        BlockPos steam = new BlockPos(20, 100, 8);
        dev.hector.electricity.multiblock.Multiblocks.assemble(level, steam, "steam_turbine");
        ElectricalBlockEntity turbine = (ElectricalBlockEntity) level.getBlockEntity(steam);
        if (turbine != null) {
            turbine.addFuel(400);
            turbine.solveNow(level);
        }
        boolean steamOn = turbine != null
                && dev.hector.electricity.multiblock.Multiblocks.isFormed(level, steam, "steam_turbine")
                && turbine.statusLine().contains("AC ")
                && level.getBlockState(steam).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT);
        lines.add((steamOn ? "PASS" : "FAIL") + " assembled steam turbine status=" + (turbine == null ? "missing" : turbine.statusLine()));

        BlockPos diesel = new BlockPos(28, 100, 8);
        dev.hector.electricity.multiblock.Multiblocks.assemble(level, diesel, "diesel_generator");
        ElectricalBlockEntity dieselEntity = (ElectricalBlockEntity) level.getBlockEntity(diesel);
        if (dieselEntity != null) {
            dieselEntity.addFuel(400);
            dieselEntity.solveNow(level);
        }
        boolean dieselOn = dieselEntity != null
                && dev.hector.electricity.multiblock.Multiblocks.isFormed(level, diesel, "diesel_generator")
                && dieselEntity.statusLine().contains("AC ");
        lines.add((dieselOn ? "PASS" : "FAIL") + " assembled diesel generator status=" + (dieselEntity == null ? "missing" : dieselEntity.statusLine()));

        BlockPos hub = new BlockPos(36, 110, 8);
        dev.hector.electricity.multiblock.Multiblocks.assemble(level, hub, "modern_wind_turbine");
        ElectricalBlockEntity wind = (ElectricalBlockEntity) level.getBlockEntity(hub);
        if (wind != null) {
            wind.solveNow(level);
        }
        boolean windOn = wind != null
                && dev.hector.electricity.multiblock.Multiblocks.isFormed(level, hub, "modern_wind_turbine")
                && wind.statusLine().contains("AC ");
        lines.add((windOn ? "PASS" : "FAIL") + " assembled wind turbine status=" + (wind == null ? "missing" : wind.statusLine())
                + " inspect=" + dev.hector.electricity.multiblock.Multiblocks.inspect(level, hub, "modern_wind_turbine"));
        return looseIdle && steamOn && dieselOn && windOn;
    }

    private static boolean playCables(List<String> lines) {
        ServerLevel level = server.overworld();
        boolean ok = true;

        BlockPos isolated = new BlockPos(0, 84, 48);
        place(level, isolated, "dc_cable");
        var isolatedState = level.getBlockState(isolated);
        boolean straight = isolatedState.getBlock() instanceof dev.hector.electricity.block.CableBlock
                && !dev.hector.electricity.block.CableBlock.connected(isolatedState, net.minecraft.core.Direction.UP)
                && !dev.hector.electricity.block.CableBlock.connected(isolatedState, net.minecraft.core.Direction.EAST)
                && dev.hector.electricity.block.CableBlock.connected(isolatedState, net.minecraft.core.Direction.NORTH)
                && dev.hector.electricity.block.CableBlock.connected(isolatedState, net.minecraft.core.Direction.SOUTH);
        lines.add((straight ? "PASS" : "FAIL") + " isolated cable stays closed on unused sides state=" + isolatedState);
        ok &= straight;

        BlockPos run = new BlockPos(0, 84, 52);
        place(level, run, "dc_cable");
        place(level, run.east(), "dc_cable");
        place(level, run.east(2), "dc_cable");
        refreshCables(level, run, 2);
        var mid = level.getBlockState(run.east());
        boolean line = dev.hector.electricity.block.CableBlock.connected(mid, net.minecraft.core.Direction.WEST)
                && dev.hector.electricity.block.CableBlock.connected(mid, net.minecraft.core.Direction.EAST)
                && !dev.hector.electricity.block.CableBlock.connected(mid, net.minecraft.core.Direction.NORTH);
        lines.add((line ? "PASS" : "FAIL") + " straight DC run connects only along the line state=" + mid);
        ok &= line;

        place(level, run.east().north(), "dc_cable");
        refreshCables(level, run.east().north(), 0);
        var tee = level.getBlockState(run.east());
        boolean branched = dev.hector.electricity.block.CableBlock.connected(tee, net.minecraft.core.Direction.NORTH);
        level.setBlock(run.east().north(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3, 0);
        dev.hector.electricity.block.CableBlock.refreshAround(level, run.east().north());
        var closed = level.getBlockState(run.east());
        boolean closedAgain = branched && !dev.hector.electricity.block.CableBlock.connected(closed, net.minecraft.core.Direction.NORTH);
        lines.add((closedAgain ? "PASS" : "FAIL") + " T-junction opens and closes branched=" + branched + " closed=" + closed);
        ok &= closedAgain;

        BlockPos mismatch = new BlockPos(8, 84, 52);
        place(level, mismatch, "dc_cable");
        place(level, mismatch.east(), "ac_three_phase_cable");
        refreshCables(level, mismatch, 1);
        boolean separated = !dev.hector.electricity.block.CableBlock.connected(level.getBlockState(mismatch), net.minecraft.core.Direction.EAST)
                && !dev.hector.electricity.block.CableBlock.connected(level.getBlockState(mismatch.east()), net.minecraft.core.Direction.WEST);
        lines.add((separated ? "PASS" : "FAIL") + " DC and three-phase cables do not connect");
        ok &= separated;

        BlockPos pile = new BlockPos(0, 84, 56);
        place(level, pile, "voltaic_pile");
        place(level, pile.east(), "dc_cable");
        place(level, pile.east(2), "arc_lamp");
        refreshCables(level, pile.east(), 0);
        ElectricalBlockEntity lamp = (ElectricalBlockEntity) level.getBlockEntity(pile.east(2));
        if (lamp != null) {
            lamp.solveNow(level);
        }
        boolean dcNetwork = lamp != null && lamp.status().contains("Running");
        lines.add((dcNetwork ? "PASS" : "FAIL") + " DC network status=" + (lamp == null ? "missing" : lamp.statusLine()));
        ok &= dcNetwork;

        BlockPos ac = new BlockPos(0, 84, 60);
        place(level, ac, "alternator");
        ElectricalBlockEntity alternator = (ElectricalBlockEntity) level.getBlockEntity(ac);
        if (alternator != null) {
            alternator.addFuel(400);
        }
        place(level, ac.east(), "ac_three_phase_cable");
        place(level, ac.east(2), "ac_induction_motor");
        refreshCables(level, ac.east(), 0);
        ElectricalBlockEntity motor = (ElectricalBlockEntity) level.getBlockEntity(ac.east(2));
        if (motor != null) {
            motor.solveNow(level);
        }
        boolean threePhase = motor != null && motor.status().contains("Running");
        lines.add((threePhase ? "PASS" : "FAIL") + " three-phase network status=" + (motor == null ? "missing" : motor.statusLine()));
        ok &= threePhase;

        BlockPos home = new BlockPos(0, 84, 64);
        place(level, home, "alternator");
        ElectricalBlockEntity homeSource = (ElectricalBlockEntity) level.getBlockEntity(home);
        if (homeSource != null) {
            homeSource.addFuel(400);
        }
        place(level, home.east(), "ac_three_phase_cable");
        place(level, home.east(2), "step_down_transformer");
        place(level, home.east(3), "ac_single_phase_cable");
        place(level, home.east(4), "street_light");
        refreshCables(level, home.east(), 0);
        refreshCables(level, home.east(3), 0);
        ElectricalBlockEntity street = (ElectricalBlockEntity) level.getBlockEntity(home.east(4));
        if (street != null) {
            street.solveNow(level);
        }
        boolean household = street != null && street.status().contains("Running");
        lines.add((household ? "PASS" : "FAIL") + " three-phase to single-phase status=" + (street == null ? "missing" : street.statusLine()));
        ok &= household;

        BlockPos wrong = new BlockPos(0, 84, 68);
        place(level, wrong, "alternator");
        ElectricalBlockEntity wrongSource = (ElectricalBlockEntity) level.getBlockEntity(wrong);
        if (wrongSource != null) {
            wrongSource.addFuel(400);
        }
        place(level, wrong.east(), "ac_three_phase_cable");
        place(level, wrong.east(2), "street_light");
        refreshCables(level, wrong.east(), 0);
        ElectricalBlockEntity wrongLight = (ElectricalBlockEntity) level.getBlockEntity(wrong.east(2));
        if (wrongLight != null) {
            wrongLight.solveNow(level);
        }
        boolean blockedLight = wrongLight != null && !wrongLight.status().contains("Running");
        lines.add((blockedLight ? "PASS" : "FAIL") + " street light rejects three-phase status=" + (wrongLight == null ? "missing" : wrongLight.statusLine()));
        ok &= blockedLight;

        BlockPos dcToAc = new BlockPos(0, 84, 72);
        place(level, dcToAc, "steam_dynamo");
        ElectricalBlockEntity dynamo = (ElectricalBlockEntity) level.getBlockEntity(dcToAc);
        if (dynamo != null) {
            dynamo.addFuel(400);
        }
        place(level, dcToAc.east(), "dc_cable");
        place(level, dcToAc.east(2), "inverter");
        place(level, dcToAc.east(3), "ac_single_phase_cable");
        place(level, dcToAc.east(4), "street_light");
        refreshCables(level, dcToAc.east(), 0);
        refreshCables(level, dcToAc.east(3), 0);
        ElectricalBlockEntity inverted = (ElectricalBlockEntity) level.getBlockEntity(dcToAc.east(4));
        if (inverted != null) {
            inverted.solveNow(level);
        }
        boolean inverterOk = inverted != null && inverted.status().contains("Running");
        lines.add((inverterOk ? "PASS" : "FAIL") + " inverter DC to single-phase status=" + (inverted == null ? "missing" : inverted.statusLine()));
        ok &= inverterOk;

        BlockPos acToDc = new BlockPos(0, 84, 76);
        place(level, acToDc, "alternator");
        ElectricalBlockEntity acDcSource = (ElectricalBlockEntity) level.getBlockEntity(acToDc);
        if (acDcSource != null) {
            acDcSource.addFuel(400);
        }
        place(level, acToDc.east(), "ac_three_phase_cable");
        place(level, acToDc.east(2), "ac_distribution_panel");
        place(level, acToDc.east(3), "ac_single_phase_cable");
        place(level, acToDc.east(4), "rectifier");
        place(level, acToDc.east(5), "dc_cable");
        place(level, acToDc.east(6), "dc_motor");
        refreshCables(level, acToDc.east(), 0);
        refreshCables(level, acToDc.east(3), 0);
        refreshCables(level, acToDc.east(5), 0);
        ElectricalBlockEntity rectified = (ElectricalBlockEntity) level.getBlockEntity(acToDc.east(6));
        if (rectified != null) {
            rectified.solveNow(level);
        }
        boolean rectifierOk = rectified != null && rectified.status().contains("Running");
        lines.add((rectifierOk ? "PASS" : "FAIL") + " rectifier single-phase to DC status=" + (rectified == null ? "missing" : rectified.statusLine()));
        ok &= rectifierOk;

        BlockPos legacy = new BlockPos(0, 84, 80);
        place(level, legacy, "voltaic_pile");
        place(level, legacy.east(), "copper_wire_block");
        place(level, legacy.east(2), "arc_lamp");
        dev.hector.electricity.cable.CableMigration.migrateIfLegacy(level, legacy.east());
        boolean migrated = level.getBlockState(legacy.east()).is(ModContent.BLOCKS.get("dc_cable"));
        refreshCables(level, legacy.east(), 0);
        ElectricalBlockEntity migratedLamp = (ElectricalBlockEntity) level.getBlockEntity(legacy.east(2));
        if (migratedLamp != null) {
            migratedLamp.solveNow(level);
        }
        boolean migratedPower = migrated && migratedLamp != null && migratedLamp.status().contains("Running");
        lines.add((migratedPower ? "PASS" : "FAIL") + " legacy copper wire migrated to " + level.getBlockState(legacy.east()).getBlock()
                + " status=" + (migratedLamp == null ? "missing" : migratedLamp.statusLine()));
        ok &= migratedPower;

        ServerPlayer player = mockPlayer(level);
        player.setYRot(-90.0f);
        player.setXRot(0.0f);
        player.setYHeadRot(-90.0f);
        BlockPos facePos = new BlockPos(12, 84, 52);
        var hit = new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(facePos),
                net.minecraft.core.Direction.UP,
                facePos.below(),
                false
        );
        var context = new net.minecraft.world.item.context.BlockPlaceContext(
                player,
                net.minecraft.world.InteractionHand.MAIN_HAND,
                new ItemStack(ModContent.ITEMS.get("dc_cable")),
                hit
        );
        var placed = ModContent.BLOCKS.get("dc_cable").getStateForPlacement(context);
        boolean oriented = placed != null
                && placed.getValue(dev.hector.electricity.block.CableBlock.AXIS) == context.getNearestLookingDirection().getAxis()
                && context.getNearestLookingDirection().getAxis().isHorizontal();
        player.setXRot(-90.0f);
        var upContext = new net.minecraft.world.item.context.BlockPlaceContext(
                player,
                net.minecraft.world.InteractionHand.MAIN_HAND,
                new ItemStack(ModContent.ITEMS.get("dc_cable")),
                hit
        );
        var upPlaced = ModContent.BLOCKS.get("dc_cable").getStateForPlacement(upContext);
        boolean vertical = upPlaced != null && upPlaced.getValue(dev.hector.electricity.block.CableBlock.AXIS) == net.minecraft.core.Direction.Axis.Y;
        lines.add((oriented && vertical ? "PASS" : "FAIL") + " placement orientation horizontal=" + (placed == null ? "null" : placed.getValue(dev.hector.electricity.block.CableBlock.AXIS))
                + " vertical=" + (upPlaced == null ? "null" : upPlaced.getValue(dev.hector.electricity.block.CableBlock.AXIS))
                + " look=" + context.getNearestLookingDirection());
        ok &= oriented && vertical;
        return ok;
    }

    private static void refreshCables(ServerLevel level, BlockPos start, int length) {
        for (int i = 0; i <= length; i++) {
            dev.hector.electricity.block.CableBlock.refreshAround(level, start.offset(i, 0, 0));
        }
    }

    static void place(ServerLevel level, BlockPos pos, String id) {
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        Block block = ModContent.BLOCKS.get(id);
        level.setBlock(pos, block.defaultBlockState(), 3, 0);
        if (block instanceof dev.hector.electricity.block.CableBlock) {
            dev.hector.electricity.block.CableBlock.refreshAround(level, pos);
        }
    }

    private static int indexOf(List<RecipeSpec> recipes, String resultId) {
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).resultId().equals(resultId) && !recipes.get(i).alternate()) {
                return i;
            }
        }
        return 0;
    }

    private static void give(ServerPlayer player, String id, int count) {
        Item item = ModContent.ITEMS.get(id);
        player.getInventory().add(new ItemStack(item, count));
    }

    private static int count(ServerPlayer player, Item item) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && stack.is(holder -> holder.value() == item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static boolean checkSurvivalLoop(List<String> lines) {
        boolean ok = checkTranslations(lines);
        ok &= checkCreativeTab(lines);
        ok &= checkLoot(lines);
        ok &= checkCooking(lines);
        ok &= checkTableCrafting(lines);
        ok &= checkHammerSurvivesCraft(lines);
        ok &= checkCrusher(lines);
        ok &= checkWorkingMachines(lines);
        ok &= checkGridHelpers(lines);
        ok &= checkFurnaceRecipes(lines);
        return ok;
    }

    private static boolean checkTranslations(List<String> lines) {
        boolean ok = true;
        int checked = 0;
        try (var stream = EndToEndProbe.class.getResourceAsStream("/assets/electricity_through_the_ages/lang/en_us.json")) {
            if (stream == null) {
                lines.add("FAIL translations missing en_us.json");
                return false;
            }
            String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            for (String id : ModContent.ITEMS.keySet()) {
                String itemKey = "item.electricity_through_the_ages." + id;
                String blockKey = "block.electricity_through_the_ages." + id;
                boolean named = json.contains("\"" + itemKey + "\"") || json.contains("\"" + blockKey + "\"");
                ItemStack stack = new ItemStack(ModContent.ITEMS.get(id));
                String shown = stack.getHoverName().getString();
                boolean raw = shown.startsWith("item.electricity_through_the_ages.")
                        || shown.startsWith("block.electricity_through_the_ages.")
                        || shown.equals(stack.getItem().getDescriptionId());
                if (!named || raw) {
                    ok = false;
                    lines.add("FAIL translation " + id + " shown=" + shown + " named=" + named);
                }
                checked++;
            }
        } catch (Exception error) {
            ok = false;
            lines.add("FAIL translations " + error);
        }
        lines.add((ok ? "PASS" : "FAIL") + " translations checked=" + checked);
        return ok;
    }

    private static boolean checkCreativeTab(List<String> lines) {
        var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(ModContent.id("main"));
        if (tab == null) {
            lines.add("FAIL creative tab missing");
            return false;
        }
        var parameters = new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(
                server.getWorldData().enabledFeatures(),
                true,
                server.registryAccess()
        );
        tab.buildContents(parameters);
        var search = net.minecraft.world.item.CreativeModeTabs.searchTab();
        search.buildContents(parameters);
        boolean ok = "Electricity Through the Ages".equals(tab.getDisplayName().getString())
                && tab.getIconItem().is(holder -> holder.value() == ModContent.ITEMS.get("voltaite_ingot"));
        int missing = 0;
        for (String id : ModContent.TAB_ORDER) {
            Item item = ModContent.ITEMS.get(id);
            ItemStack stack = new ItemStack(item);
            if (item == null || !tab.contains(stack) || !search.contains(stack)) {
                ok = false;
                missing++;
                lines.add("FAIL creative missing " + id);
            }
        }
        int hiddenLegacy = 0;
        for (String id : ModContent.ITEMS.keySet()) {
            if (dev.hector.electricity.cable.CablePorts.isLegacyCable(id)
                    || ModContent.BLOCKS.get(id) instanceof dev.hector.electricity.block.CableBlock) {
                hiddenLegacy++;
                continue;
            }
            if (!ModContent.TAB_ORDER.contains(id)) {
                ok = false;
                lines.add("FAIL creative order missing " + id);
            }
        }
        if (ModContent.TAB_ORDER.size() + hiddenLegacy != ModContent.ITEMS.size()) {
            ok = false;
            lines.add("FAIL creative order size=" + ModContent.TAB_ORDER.size() + " items=" + ModContent.ITEMS.size());
        }
        lines.add((ok ? "PASS" : "FAIL") + " creative tab title=" + tab.getDisplayName().getString()
                + " items=" + tab.getDisplayItems().size() + " missing=" + missing);
        return ok;
    }

    private static boolean checkLoot(List<String> lines) {
        ServerLevel level = server.overworld();
        boolean ok = true;
        ItemStack iron = enchantedPick(false);
        ItemStack silk = enchantedPick(true);
        ItemStack wood = new ItemStack(Items.WOODEN_PICKAXE);
        ok &= expectDrop(lines, level, "voltaite_ore", iron, "raw_voltaite", false);
        ok &= expectDrop(lines, level, "deepslate_voltaite_ore", iron, "raw_voltaite", false);
        ok &= expectDrop(lines, level, "voltaite_ore", silk, "voltaite_ore", false);
        ok &= expectDrop(lines, level, "deepslate_voltaite_ore", silk, "deepslate_voltaite_ore", false);
        boolean woodenBlocked = ModContent.BLOCKS.get("voltaite_ore").defaultBlockState().requiresCorrectToolForDrops()
                && ModContent.BLOCKS.get("deepslate_voltaite_ore").defaultBlockState().requiresCorrectToolForDrops();
        level.setBlock(new BlockPos(8, 90, 8), ModContent.BLOCKS.get("voltaite_ore").defaultBlockState(), 3, 0);
        boolean tagged = level.getBlockState(new BlockPos(8, 90, 8)).is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
                && level.getBlockState(new BlockPos(8, 90, 8)).is(net.minecraft.tags.BlockTags.NEEDS_IRON_TOOL);
        if (!woodenBlocked || !tagged) {
            ok = false;
            lines.add("FAIL ore tool tags woodenBlocked=" + woodenBlocked + " tagged=" + tagged + " wood=" + wood.getItem());
        }
        for (String blockId : ModContent.BLOCK_IDS) {
            if (blockId.equals("voltaite_ore") || blockId.equals("deepslate_voltaite_ore")) {
                continue;
            }
            if (blockId.equals("wire_bundle")) {
                // Wires drop from the block entity, one item per wire; the loot table itself is empty.
                ok &= expectDrop(lines, level, blockId, iron, "air", true);
                continue;
            }
            if (ModContent.BLOCKS.get(blockId) instanceof dev.hector.electricity.block.CableBlock cable) {
                ok &= expectWires(lines, level, blockId, iron, cable.kind());
                continue;
            }
            String dropId = blockId;
            if (dev.hector.electricity.cable.CablePorts.isLegacyCable(blockId)) {
                dropId = dev.hector.electricity.cable.CablePorts.migratedId(blockId);
            }
            ok &= expectDrop(lines, level, blockId, iron, dropId, false);
        }
        lines.add((ok ? "PASS" : "FAIL") + " loot tables and ore drops");
        return ok;
    }

    /** A legacy 0.6 cable breaks into its separate thin wires. */
    private static boolean expectWires(List<String> lines, ServerLevel level, String blockId, ItemStack tool, dev.hector.electricity.cable.CableKind kind) {
        BlockPos pos = new BlockPos(8, 90, 8);
        level.setBlock(pos, ModContent.BLOCKS.get(blockId).defaultBlockState(), 3, 0);
        List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), null, tool);
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3, 0);
        java.util.Set<String> got = new java.util.TreeSet<>();
        for (ItemStack stack : drops) {
            got.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
        }
        java.util.Set<String> want = new java.util.TreeSet<>();
        if (dev.hector.electricity.cable.CablePorts.isLegacyCable(blockId)
                && ModContent.BLOCKS.get(dev.hector.electricity.cable.CablePorts.migratedId(blockId)) instanceof dev.hector.electricity.block.CableBlock target) {
            kind = target.kind();
        }
        for (dev.hector.electricity.engine.Conductor conductor : dev.hector.electricity.wire.Wiring.legacyConductors(kind)) {
            want.add(dev.hector.electricity.wire.WireIds.id(conductor, dev.hector.electricity.engine.WireGauge.LOW));
        }
        boolean ok = got.equals(want);
        if (!ok) {
            lines.add("FAIL loot " + blockId + " drops=" + got + " expected=" + want);
        }
        return ok;
    }

    private static boolean expectDrop(List<String> lines, ServerLevel level, String blockId, ItemStack tool, String dropId, boolean expectEmpty) {
        BlockPos pos = new BlockPos(8, 90, 8);
        level.getChunk(0, 0);
        Block block = ModContent.BLOCKS.get(blockId);
        var drops = Block.getDrops(block.defaultBlockState(), level, pos, level.getBlockEntity(pos), null, tool);
        boolean empty = drops.isEmpty() || drops.stream().allMatch(ItemStack::isEmpty);
        boolean matched = drops.stream().anyMatch(stack -> !stack.isEmpty() && stack.is(holder -> holder.value() == ModContent.ITEMS.get(dropId)));
        boolean ok = expectEmpty ? empty : matched;
        if (!ok) {
            lines.add("FAIL loot " + blockId + " tool=" + tool.getItem() + " drops=" + drops);
        }
        var table = server.reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, ModContent.id("blocks/" + blockId))
        );
        if (table == null || table == net.minecraft.world.level.storage.loot.LootTable.EMPTY) {
            lines.add("FAIL loot table missing " + blockId);
            return false;
        }
        return ok;
    }

    static ItemStack enchantedPick(boolean silk) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        var enchantments = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        pick.enchant(enchantments.getOrThrow(silk
                ? net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH
                : net.minecraft.world.item.enchantment.Enchantments.FORTUNE), silk ? 1 : 3);
        return pick;
    }

    private static boolean checkCooking(List<String> lines) {
        boolean ok = true;
        for (String input : List.of("raw_voltaite", "voltaite_ore", "deepslate_voltaite_ore", "voltaite_dust")) {
            ok &= cooks(lines, input, net.minecraft.world.item.crafting.RecipeType.SMELTING, "smelting");
            ok &= cooks(lines, input, net.minecraft.world.item.crafting.RecipeType.BLASTING, "blasting");
        }
        lines.add((ok ? "PASS" : "FAIL") + " smelting and blasting");
        return ok;
    }

    private static boolean cooks(List<String> lines, String input, net.minecraft.world.item.crafting.RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> type, String label) {
        ItemStack stack = new ItemStack(ModContent.ITEMS.get(input));
        var found = server.getRecipeManager().getRecipeFor(type, new net.minecraft.world.item.crafting.SingleRecipeInput(stack), server.overworld());
        if (found.isEmpty()) {
            lines.add("FAIL " + label + " missing for " + input);
            return false;
        }
        ItemStack result = found.get().value().assemble(new net.minecraft.world.item.crafting.SingleRecipeInput(stack));
        boolean ok = result.is(holder -> holder.value() == ModContent.ITEMS.get("voltaite_ingot"));
        if (!ok) {
            lines.add("FAIL " + label + " " + input + " -> " + result);
        }
        return ok;
    }

    private static boolean checkTableCrafting(List<String> lines) {
        boolean ok = true;
        ok &= crafts(lines, "electrician_handbook", List.of(
                new ItemStack(Items.BOOK), new ItemStack(Items.COPPER_INGOT), new ItemStack(Items.PAPER)
        ), "electrician_handbook", 1);
        ok &= crafts(lines, "engineers_hammer", List.of(
                new ItemStack(Items.IRON_INGOT), ItemStack.EMPTY, ItemStack.EMPTY,
                new ItemStack(Items.STICK), ItemStack.EMPTY, ItemStack.EMPTY,
                new ItemStack(Items.STICK), ItemStack.EMPTY, ItemStack.EMPTY
        ), "engineers_hammer", 1);
        ok &= crafts(lines, "copper_plate", List.of(
                new ItemStack(ModContent.ITEMS.get("engineers_hammer")), new ItemStack(Items.COPPER_INGOT)
        ), "copper_plate", 1);
        ok &= crafts(lines, "copper_wire", List.of(
                new ItemStack(ModContent.ITEMS.get("wire_cutters")), new ItemStack(ModContent.ITEMS.get("copper_plate"))
        ), "copper_wire", 2);
        ok &= crafts(lines, "voltaic_bench", List.of(
                new ItemStack(Items.COPPER_INGOT), new ItemStack(ModContent.ITEMS.get("voltaite_ingot")), new ItemStack(Items.COPPER_INGOT),
                new ItemStack(ModContent.ITEMS.get("copper_plate")), new ItemStack(Items.OAK_PLANKS), new ItemStack(ModContent.ITEMS.get("copper_plate")),
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)
        ), "voltaic_bench", 1);
        lines.add((ok ? "PASS" : "FAIL") + " crafting table recipes");
        return ok;
    }

    private static boolean crafts(List<String> lines, String label, List<ItemStack> stacks, String resultId, int count) {
        int width = stacks.size() == 9 ? 3 : stacks.size() == 4 ? 2 : stacks.size();
        int height = stacks.size() == 9 ? 3 : stacks.size() == 4 ? 2 : 1;
        if (stacks.size() == 2) {
            width = 2;
            height = 1;
        }
        var input = net.minecraft.world.item.crafting.CraftingInput.of(width, height, stacks);
        var found = server.getRecipeManager().getRecipeFor(
                net.minecraft.world.item.crafting.RecipeType.CRAFTING,
                input,
                server.overworld()
        );
        if (found.isEmpty()) {
            lines.add("FAIL craft missing " + label);
            return false;
        }
        ItemStack result = found.get().value().assemble(input);
        boolean ok = result.getCount() == count && result.is(holder -> holder.value() == ModContent.ITEMS.get(resultId));
        if (!ok) {
            lines.add("FAIL craft " + label + " -> " + result);
        }
        return ok;
    }

    private static boolean checkHammerSurvivesCraft(List<String> lines) {
        ServerLevel level = server.overworld();
        ServerPlayer player = mockPlayer(level);
        try {
            var menu = new net.minecraft.world.inventory.CraftingMenu(
                    1,
                    player.getInventory(),
                    net.minecraft.world.inventory.ContainerLevelAccess.create(level, player.blockPosition())
            );
            player.containerMenu = menu;
            ItemStack hammer = new ItemStack(ModContent.ITEMS.get("engineers_hammer"));
            menu.getSlot(1).set(hammer);
            menu.getSlot(2).set(new ItemStack(Items.COPPER_INGOT));
            menu.slotsChanged(menu.getSlot(1).container);
            menu.clicked(0, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, player);
            ItemStack carried = menu.getCarried();
            if (!carried.isEmpty() && carried.is(holder -> holder.value() == ModContent.ITEMS.get("copper_plate"))) {
                player.getInventory().placeItemBackInInventory(carried.copy(), net.minecraft.util.Prediction.SERVER_ONLY);
                menu.setCarried(ItemStack.EMPTY);
            }
            int plates = count(player, ModContent.ITEMS.get("copper_plate"));
            ItemStack kept = ItemStack.EMPTY;
            if (menu.getSlot(1).getItem().is(holder -> holder.value() == ModContent.ITEMS.get("engineers_hammer"))) {
                kept = menu.getSlot(1).getItem();
            }
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (!stack.isEmpty() && stack.is(holder -> holder.value() == ModContent.ITEMS.get("engineers_hammer"))) {
                    kept = stack;
                }
            }
            boolean ok = plates >= 1 && !kept.isEmpty() && kept.getDamageValue() >= 1;
            lines.add((ok ? "PASS" : "FAIL") + " hammer craft plates=" + plates + " kept=" + kept + " damage=" + (kept.isEmpty() ? -1 : kept.getDamageValue()));
            return ok;
        } catch (Throwable error) {
            lines.add("FAIL hammer craft " + error);
            error.printStackTrace();
            return false;
        }
    }

    /** Lamps, the switch, the electric furnace, the portable battery, and one-time placement points. */
    private static boolean checkWorkingMachines(List<String> lines) {
        ServerLevel level = server.overworld();
        ServerPlayer player = mockPlayer(level);
        var lit = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

        BlockPos pile = new BlockPos(4, 92, 10);
        place(level, pile, "voltaic_pile");
        place(level, pile.east(), "knife_switch");
        place(level, pile.east(2), "arc_lamp");
        ElectricalBlockEntity knife = (ElectricalBlockEntity) level.getBlockEntity(pile.east());
        ElectricalBlockEntity lamp = (ElectricalBlockEntity) level.getBlockEntity(pile.east(2));
        lamp.solveNow(level);
        boolean shines = level.getBlockState(pile.east(2)).getValue(lit);
        knife.setOpen(true);
        lamp.solveNow(level);
        boolean dark = !level.getBlockState(pile.east(2)).getValue(lit);

        BlockPos dynamo = new BlockPos(4, 92, 14);
        place(level, dynamo, "steam_dynamo");
        place(level, dynamo.east(), "electric_furnace");
        ((ElectricalBlockEntity) level.getBlockEntity(dynamo)).addFuel(400);
        ItemStack iron = new ItemStack(Items.RAW_IRON, 10);
        ((ElectricalBlockEntity) level.getBlockEntity(dynamo.east())).smelt(player, iron);
        boolean smelted = iron.getCount() == 2 && count(player, Items.IRON_INGOT) == 8;

        BlockPos storage = new BlockPos(4, 92, 18);
        place(level, storage, "lead_acid_battery");
        ElectricalBlockEntity battery = (ElectricalBlockEntity) level.getBlockEntity(storage);
        ItemStack portable = new ItemStack(ModContent.ITEMS.get("portable_battery"));
        battery.usePortableBattery(player, portable);
        boolean moved = battery.storedWattHours() == 50.0 && portable.getDamageValue() == 100;

        ElectricProgress.addOnce(level, player, 60, "place:e2e-once");
        int first = ElectricProgress.level(player);
        ElectricProgress.addOnce(level, player, 60, "place:e2e-once");
        boolean once = first == 3 && ElectricProgress.level(player) == first;

        boolean ok = shines && dark && smelted && moved && once;
        lines.add((ok ? "PASS" : "FAIL") + " working machines lampOn=" + shines + " switchOff=" + dark
                + " smelted=" + smelted + " portable=" + moved + " pointsOnce=" + once);
        return ok;
    }

    /** The electric bell, sensor, voltage regulator, grid controller, and charging station. */
    private static boolean checkGridHelpers(List<String> lines) {
        ServerLevel level = server.overworld();

        BlockPos pile = new BlockPos(4, 92, 22);
        place(level, pile, "voltaic_pile");
        place(level, pile.east(), "knife_switch");
        place(level, pile.east(2), "electric_bell");
        ElectricalBlockEntity knife = entity(level, pile.east());
        ElectricalBlockEntity bell = entity(level, pile.east(2));
        knife.setOpen(true);
        bell.solveCycle(level);
        boolean quiet = bell.lastRing() < 0;
        knife.setOpen(false);
        bell.solveCycle(level);
        boolean rings = quiet && bell.lastRing() == level.getGameTime();

        // Redstone wire beside the sensor shows that the signal reaches other blocks.
        BlockPos storage = new BlockPos(4, 92, 26);
        place(level, storage, "lead_acid_battery");
        place(level, storage.east(), "sensor");
        ElectricalBlockEntity battery = entity(level, storage);
        ElectricalBlockEntity sensor = entity(level, storage.east());
        sensor.solveNow(level);
        int empty = level.getSignal(storage.east(), net.minecraft.core.Direction.EAST);
        BlockPos wire = storage.east(2);
        level.setBlock(wire.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3, 0);
        level.setBlock(wire, net.minecraft.world.level.block.Blocks.REDSTONE_WIRE.defaultBlockState(), 3, 0);
        ServerPlayer player = mockPlayer(level);
        for (int i = 0; i < 20; i++) {
            battery.usePortableBattery(player, new ItemStack(ModContent.ITEMS.get("portable_battery")));
        }
        sensor.solveNow(level);
        int half = level.getSignal(storage.east(), net.minecraft.core.Direction.EAST);
        int onWire = level.getBlockState(wire).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWER);
        boolean senses = empty == 0 && half == 8 && onWire == 8;

        // A long line sags, and the regulator makes up for it.
        BlockPos line = new BlockPos(0, 94, 48);
        place(level, line, "alternator");
        entity(level, line).addFuel(4000);
        int length = 300;
        for (int x = 1; x <= length; x++) {
            place(level, line.offset(x, 0, 0), "ac_three_phase_cable");
        }
        BlockPos end = line.offset(length + 1, 0, 0);
        place(level, end, "ac_induction_motor");
        place(level, end.above(), "ac_induction_motor");
        place(level, end.below(), "ac_induction_motor");
        refreshCables(level, line, length);
        ElectricalBlockEntity motor = entity(level, end);
        motor.solveNow(level);
        String sagging = motor.status();
        place(level, end.east(), "voltage_regulator");
        motor.solveNow(level);
        String held = motor.status();
        boolean regulates = sagging.startsWith("Voltage too low") && held.startsWith("Running (240 V");

        // 2,000 W for eleven 400 W motors: without a controller they all stop.
        BlockPos plant = new BlockPos(4, 94, 60);
        place(level, plant, "alternator");
        entity(level, plant).addFuel(4000);
        place(level, plant.east(), "ac_three_phase_cable");
        List<ElectricalBlockEntity> motors = new ArrayList<>();
        for (int x = 2; x <= 12; x++) {
            place(level, plant.east(x), "ac_induction_motor");
            motors.add(entity(level, plant.east(x)));
        }
        refreshCables(level, plant, 2);
        motors.getFirst().solveNow(level);
        String shortOfPower = motors.getFirst().status();
        long before = motors.stream().filter(one -> one.status().startsWith("Running")).count();
        place(level, plant.above(), "grid_controller");
        motors.getFirst().solveNow(level);
        long after = motors.stream().filter(one -> one.status().startsWith("Running")).count();
        long off = motors.stream().filter(one -> one.status().startsWith("Switched off")).count();
        String controller = entity(level, plant.above()).status();
        boolean sheds = before == 0 && shortOfPower.startsWith("Not enough power") && after > 0 && off > 0 && after + off == 11;

        BlockPos dynamo = new BlockPos(4, 92, 30);
        place(level, dynamo, "steam_dynamo");
        place(level, dynamo.east(), "charging_station");
        entity(level, dynamo).addFuel(400);
        boolean charges = level.getBlockEntity(dynamo.east()) instanceof ElectricalBlockEntity;
        String charging = "no block entity";
        if (charges) {
            entity(level, dynamo.east()).solveCycle(level);
            charges = entity(level, dynamo.east()).storedWattHours() > 0;
            charging = entity(level, dynamo.east()).status();
        }

        lines.add((rings ? "PASS" : "FAIL") + " electric bell quietWhenOpen=" + quiet + " status=" + bell.status());
        lines.add((senses ? "PASS" : "FAIL") + " sensor empty=" + empty + " half=" + half + " wire=" + onWire + " status=" + sensor.status());
        lines.add((regulates ? "PASS" : "FAIL") + " voltage regulator before=" + sagging + " after=" + held);
        lines.add((sheds ? "PASS" : "FAIL") + " grid controller before=" + before + " " + shortOfPower + " after=" + after + " off=" + off + " status=" + controller);
        lines.add((charges ? "PASS" : "FAIL") + " charging station " + charging);
        return rings && senses && regulates && sheds && charges;
    }

    /** The electric furnace must give what a normal furnace gives, for every smelting recipe that is loaded. */
    private static boolean checkFurnaceRecipes(List<String> lines) {
        ServerLevel level = server.overworld();
        BlockPos dynamo = new BlockPos(4, 92, 34);
        place(level, dynamo, "steam_dynamo");
        place(level, dynamo.east(), "electric_furnace");
        entity(level, dynamo).addFuel(4000);
        ServerPlayer player = mockPlayer(level);
        // Logs were never in the old fixed list.
        ItemStack logs = new ItemStack(Items.OAK_LOG, 3);
        boolean used = entity(level, dynamo.east()).smelt(player, logs);
        boolean charcoal = used && logs.isEmpty() && count(player, Items.CHARCOAL) == 3;
        boolean refused = !entity(level, dynamo.east()).smelt(player, new ItemStack(Items.STICK));

        int smeltable = 0;
        int wrong = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack stack = new ItemStack(item);
            if (stack.isEmpty()) {
                continue;
            }
            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(stack);
            var found = server.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, input, level);
            ItemStack given = dev.hector.electricity.craft.FurnaceRecipes.result(level, stack);
            if (found.isEmpty() ? !given.isEmpty() : !ItemStack.matches(given, found.get().value().assemble(input))) {
                wrong++;
            }
            smeltable += found.isEmpty() ? 0 : 1;
        }
        boolean ok = charcoal && refused && wrong == 0 && smeltable > 50;
        lines.add((ok ? "PASS" : "FAIL") + " electric furnace recipes smeltable=" + smeltable + " wrong=" + wrong
                + " charcoal=" + charcoal + " refusesStick=" + refused);
        return ok;
    }

    private static ElectricalBlockEntity entity(ServerLevel level, BlockPos pos) {
        return (ElectricalBlockEntity) level.getBlockEntity(pos);
    }

    private static boolean checkCrusher(List<String> lines) {
        ServerLevel level = server.overworld();
        BlockPos pile = new BlockPos(4, 92, 4);
        BlockPos crusherPos = pile.east();
        place(level, pile, "voltaic_pile");
        place(level, crusherPos, "ore_crusher");
        var crusherEntity = level.getBlockEntity(crusherPos);
        ServerPlayer player = mockPlayer(level);
        if (!(crusherEntity instanceof ElectricalBlockEntity crusher)) {
            var crusherBlock = ModContent.BLOCKS.get("ore_crusher");
            lines.add("FAIL crusher missing block=" + level.getBlockState(crusherPos) + " be=" + crusherEntity
                    + " class=" + crusherBlock.getClass().getName()
                    + " electrical=" + ModContent.electricalBlocks().contains(crusherBlock)
                    + " valid=" + ModContent.ELECTRICAL_ENTITY.isValid(crusherBlock.defaultBlockState())
                    + " typeBlocks=" + ModContent.electricalBlocks().size());
            return false;
        }
        crusher.solveNow(level);
        ItemStack raw = new ItemStack(ModContent.ITEMS.get("raw_voltaite"), 1);
        boolean crushed = crusher.crush(player, raw);
        int dust = count(player, ModContent.ITEMS.get("voltaite_dust"));
        boolean ok = crushed && dust >= 2 && raw.isEmpty();
        lines.add((ok ? "PASS" : "FAIL") + " crusher status=" + crusher.statusLine() + " dust=" + dust);
        return ok;
    }

    private static boolean recipeUses(String resultId, String ingredientId) {
        return RecipeCatalog.RECIPES.stream()
                .filter(recipe -> recipe.resultId().equals(resultId) && !recipe.alternate())
                .anyMatch(recipe -> recipe.ingredients().stream().anyMatch(ingredient -> ingredient.id().equals(ingredientId)));
    }
}
