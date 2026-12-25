package dev.hector.electricity.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.hector.electricity.Constants;
import dev.hector.electricity.client.guide.BuildGuideScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Press G over a controller or frame block in any inventory to open its 3D build guide. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenGuideMixin {
    @Shadow
    protected abstract SlotWidget getHoveredSlot();

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void electricity$openBuildGuide(KeyEvent event, CallbackInfoReturnable<Boolean> result) {
        if (event.key() != InputConstants.KEY_G) {
            return;
        }
        Screen self = (Screen) (Object) this;
        if (self.getFocused() instanceof EditBox) {
            return;
        }
        SlotWidget hovered = getHoveredSlot();
        if (hovered == null || hovered.slot() == null) {
            return;
        }
        ItemStack stack = hovered.slot().getItem();
        if (stack.isEmpty()) {
            return;
        }
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null || !id.getNamespace().equals(Constants.MOD_ID)) {
            return;
        }
        BuildGuideScreen guide = BuildGuideScreen.forBlock(self, id.getPath());
        if (guide != null) {
            Minecraft.getInstance().setScreenAndShow(guide);
            result.setReturnValue(true);
        }
    }
}
