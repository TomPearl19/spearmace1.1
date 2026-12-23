package ua.spearmace;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;
import ua.spearmace.mixin.GameModeAccessor;
import ua.spearmace.mixin.MinecraftAccessor;

import java.util.function.Predicate;

public class SpearMaceClient implements ClientModInitializer {
    // Тайминги в тиках (20 тиков = 1 секунда), как на видео
    private static final int MACE_TICK = 2;
    private static final int RETURN_TICK = 4;

    private KeyMapping key;
    private int tick = -1;
    private int oldSlot;
    private int maceSlot;

    @Override
    public void onInitializeClient() {
        key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.spearmace.combo", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, KeyMapping.Category.MISC));
        ClientTickEvents.START_CLIENT_TICK.register(this::onTick);
    }

    private void onTick(Minecraft mc) {
        boolean pressed = false;
        while (key.consumeClick()) pressed = true;

        if (mc.player == null || mc.gameMode == null || mc.screen != null) {
            tick = -1;
            return;
        }

        if (tick < 0) {
            if (!pressed) return;
            int spearSlot = find(mc, s -> s.has(DataComponents.PIERCING_WEAPON));
            maceSlot = find(mc, s -> s.is(Items.MACE));
            if (spearSlot < 0 || maceSlot < 0) return;
            oldSlot = mc.player.getInventory().getSelectedSlot();
            tick = 0;
            // смена и удар в одном тике, иначе копьё ждёт перезарядку
            hit(mc, spearSlot);
            return;
        }

        tick++;
        if (tick == MACE_TICK) {
            if (mc.hitResult instanceof EntityHitResult) hit(mc, maceSlot);
        } else if (tick >= RETURN_TICK) {
            select(mc, oldSlot);
            tick = -1;
        }
    }

    private static int find(Minecraft mc, Predicate<ItemStack> test) {
        for (int i = 0; i < 9; i++) {
            if (test.test(mc.player.getInventory().getItem(i))) return i;
        }
        return -1;
    }

    private static void select(Minecraft mc, int slot) {
        mc.player.getInventory().setSelectedSlot(slot);
        ((GameModeAccessor) mc.gameMode).spearmace$syncSlot();
    }

    private static void hit(Minecraft mc, int slot) {
        select(mc, slot);
        MinecraftAccessor acc = (MinecraftAccessor) mc;
        acc.spearmace$setMissTime(0);
        acc.spearmace$startAttack();
    }
}
