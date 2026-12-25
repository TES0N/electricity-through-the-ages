package dev.hector.electricity.client;

import dev.hector.electricity.block.ElectricalBlockEntity;
import dev.hector.electricity.menu.MachineMenu;
import dev.hector.electricity.multiblock.Multiblocks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** A machine with item slots. The readings come from the block the player just used. */
public class MachineMenuScreen extends AbstractContainerScreen<MachineMenu> {
    private final BlockPos pos = ClientAccess.usedMachine();

    public MachineMenuScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 248, 228);
        this.inventoryLabelX = 43;
        this.inventoryLabelY = 134;
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xF01B1F27);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 2, 0xFFC4843A);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF0C1014);
            graphics.fill(x, y, x + 16, y + 16, 0xFF2A333E);
        }
        super.extractContents(graphics);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(font, title, 10, 6, 0xFFE8F7FA);
        if (minecraft != null && minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof ElectricalBlockEntity entity) {
            int y = 20;
            String status = entity.status();
            if (Multiblocks.isController(entity.machineId())) {
                status = Multiblocks.inspect(minecraft.level, pos, entity.machineId()) + " " + status;
            }
            for (var line : font.split(Component.literal(status), 228)) {
                graphics.text(font, line, 10, y, 0xFFE6EEF2);
                y += 10;
                if (y > 60) {
                    break;
                }
            }
            if (menu.machineSlots() == 1) {
                graphics.text(font, "Burning: " + (entity.fuelTicks() + 19) / 20 + " s left", 10, 72, 0xFFFFD089);
            }
        }
        if (menu.machineSlots() == 1) {
            graphics.text(font, "Fuel", 86, 92, 0xFFD7DEE6);
        } else {
            graphics.text(font, "In", 68, 92, 0xFFD7DEE6);
            graphics.text(font, ">", 121, 92, 0xFFD7DEE6);
            graphics.text(font, "Out", 168, 92, 0xFFD7DEE6);
        }
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFFD0D7DE);
    }
}
