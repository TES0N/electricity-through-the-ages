package dev.hector.electricity.client.guide;

import dev.hector.electricity.client.HandbookScreen;
import dev.hector.electricity.engine.Handbook;
import dev.hector.electricity.engine.Structures;
import dev.hector.electricity.multiblock.Multiblocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * When electricity-client-guide.flag is in the game directory, walks the handbook and every 3D build guide once the
 * client has joined a world, saves named screenshots, checks that every model and texture loads, and writes
 * electricity-client-guide.txt. Does nothing during normal play.
 */
public final class GuideCheck {
    private static final int GAP = 24;
    private static int ticks;
    private static int waited;
    private static int stage;
    private static boolean done;
    private static boolean checked;
    private static boolean started;
    private static boolean ok = true;
    private static final List<String> LINES = new ArrayList<>();
    private static HandbookScreen handbook;
    private static BuildGuideScreen guide;

    private GuideCheck() {
    }

    public static boolean wanted(Minecraft minecraft) {
        if (!checked) {
            checked = true;
            started = Files.exists(minecraft.gameDirectory.toPath().resolve("electricity-client-guide.flag"));
        }
        return started && !done;
    }

    public static void tick(Minecraft minecraft) {
        // Item icons need a joined world, so wait until the player has been in one for a few seconds.
        if (stage == 0) {
            if (minecraft.player == null || minecraft.level == null) {
                if (++ticks > 2400) {
                    expect(false, "joined a world within two minutes");
                    finish(minecraft);
                }
                return;
            }
            if (++waited < 100) {
                return;
            }
        }
        // Keep tutorial and chat toasts out of the screenshots.
        minecraft.gui.toastManager().clear();
        ticks = stage == 0 && waited == 100 ? 0 : ticks;
        ticks++;
        if (ticks % GAP != 0) {
            return;
        }
        try {
            step(minecraft, stage++);
        } catch (Throwable error) {
            ok = false;
            LINES.add("FAIL exception at stage " + (stage - 1) + ": " + error);
            error.printStackTrace();
            finish(minecraft);
        }
    }

    private static void step(Minecraft minecraft, int at) throws Exception {
        switch (at) {
            case 0 -> {
                checkModels();
                handbook = new HandbookScreen(14);
                minecraft.setScreenAndShow(handbook);
            }
            case 1 -> shot(minecraft, "01-handbook-progress");
            case 2 -> handbook.showTitledPage("Where to find minerals");
            case 3 -> shot(minecraft, "02-handbook-ore-depths");
            case 4 -> handbook.showTitledPage("Steam turbine multiblock");
            case 5 -> shot(minecraft, "03-handbook-steam-turbine-page");
            case 6 -> handbook.showTitledPage("Tier 3 recipes: AC power");
            case 7 -> shot(minecraft, "04-handbook-recipes");
            case 8 -> {
                handbook.showTitledPage("Steam turbine multiblock");
                guide = handbook.openGuide();
                expect(guide != null, "handbook page opens the steam turbine guide");
                guide.showStep(0, false);
            }
            case 9 -> shot(minecraft, "05-guide-steam-step1-dropping");
            case 10 -> {
                guide.showStep(1, false);
                guide.settle();
            }
            case 11 -> shot(minecraft, "06-guide-steam-step2-labels");
            case 12 -> guide.showStep(guide.guide().steps().size(), false);
            case 13 -> shot(minecraft, "07-guide-steam-assembled");
            case 14 -> {
                guide.setCamera(112f, 38f, 1.05f, true);
                guide.showStep(1, false);
                guide.settle();
                guide.forceHover(4);
            }
            case 15 -> shot(minecraft, "08-guide-steam-exploded-hover");
            case 16 -> {
                guide = new BuildGuideScreen(handbook, Structures.guide("combustion_generator"), "modern_gas_generator");
                minecraft.setScreenAndShow(guide);
                guide.showStep(0, false);
                guide.settle();
            }
            case 17 -> shot(minecraft, "09-guide-combustion-step1");
            case 18 -> {
                guide = new BuildGuideScreen(handbook, Structures.guide("modern_wind_turbine"), "modern_wind_turbine");
                minecraft.setScreenAndShow(guide);
                guide.showStep(0, false);
                guide.settle();
            }
            case 19 -> shot(minecraft, "10-guide-wind-tower");
            case 20 -> {
                guide.onClose();
                expect(minecraft.gui.screen() == handbook, "closing a guide returns to the handbook");
                guide = new BuildGuideScreen(handbook, Structures.guide("steam_turbine"), "steam_turbine");
                minecraft.setScreenAndShow(guide);
                Files.writeString(dir(minecraft).resolve("electricity-guide-recording.txt"), "recording\n");
            }
            default -> {
                // Let the steam turbine guide play through once while the outside recorder captures the screen.
                if (at >= 21 + 14) {
                    Files.deleteIfExists(dir(minecraft).resolve("electricity-guide-recording.txt"));
                    expect(guide.step() >= guide.guide().steps().size() - 1, "autoplay advanced to step " + guide.step());
                    finish(minecraft);
                }
            }
        }
    }

    private static void checkModels() {
        int blocks = 0;
        for (Structures.Guide candidate : Structures.GUIDES) {
            List<String> ids = new ArrayList<>(candidate.controllers());
            candidate.parts().forEach(part -> ids.add(part.blockId()));
            for (String id : ids.stream().distinct().toList()) {
                for (boolean lit : new boolean[]{false, true}) {
                    BlockModels.Model model = BlockModels.get(id, lit);
                    blocks++;
                    expect(model.problems().isEmpty() && !model.boxes().isEmpty(), "model " + id + (lit ? " lit" : "") + " " + model.problems());
                }
            }
            for (String controller : candidate.controllers()) {
                expect(Multiblocks.layout(controller).equals(candidate.layout()), "checker layout matches guide for " + controller);
            }
        }
        List<Handbook.Page> pages = Handbook.pages(14);
        for (Structures.Guide candidate : Structures.GUIDES) {
            expect(pages.stream().anyMatch(page -> page.structure().equals(candidate.id())), "handbook page for " + candidate.id());
        }
        LINES.add("NOTE models checked=" + blocks);
        expect(dev.hector.electricity.client.ClientMenus.screensReady(), "every station and machine screen is registered");
    }

    private static void expect(boolean condition, String text) {
        ok &= condition;
        LINES.add((condition ? "PASS " : "FAIL ") + text);
    }

    private static Path dir(Minecraft minecraft) {
        return minecraft.gameDirectory.toPath();
    }

    private static void shot(Minecraft minecraft, String name) {
        Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.gameRenderer.mainRenderTarget(), 1, message -> { });
        LINES.add("SHOT " + name + " screen=" + (minecraft.gui.screen() == null ? "none" : minecraft.gui.screen().getClass().getSimpleName()));
    }

    private static void finish(Minecraft minecraft) {
        done = true;
        LINES.add(ok ? "RESULT PASS" : "RESULT FAIL");
        try {
            Files.write(dir(minecraft).resolve("electricity-client-guide.txt"), LINES, StandardCharsets.UTF_8);
        } catch (Exception error) {
            error.printStackTrace();
        }
        minecraft.stop();
    }
}
