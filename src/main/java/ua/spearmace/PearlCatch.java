package ua.spearmace;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public class PearlCatch implements ClientModInitializer {
    // Через сколько тиков после перла кидать заряд (если не ловит, попробуй 2)
    private static final int THROW_DELAY = 1;

    private boolean enabled = true;
    private int wait = -1;
    private int oldSlot = -1;

    @Override
    public void onInitializeClient() {
        KeyMapping toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.spearmace.pearlcatch", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KeyMapping.Category.MISC));

        UseItemCallback.EVENT.register((player, world, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (enabled && world.isClientSide() && !player.isSpectator()
                    && stack.is(Items.ENDER_PEARL) && !player.getCooldowns().isOnCooldown(stack)) {
                wait = THROW_DELAY;
            }
            return InteractionResult.PASS;
        });

        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            while (toggle.consumeClick()) {
                enabled = !enabled;
                if (mc.player != null) {
                    mc.player.displayClientMessage(
                            Component.literal("Перл-катч: " + (enabled ? "вкл" : "выкл")), true);
                }
            }
            onTick(mc);
        });
    }

    private void onTick(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) {
            wait = -1;
            oldSlot = -1;
            return;
        }
        // вернуть прошлый слот на следующий тик после броска
        if (oldSlot >= 0) {
            mc.player.getInventory().setSelectedSlot(oldSlot);
            oldSlot = -1;
        }
        if (wait < 0 || --wait > 0) return;
        wait = -1;

        if (usable(mc, mc.player.getOffhandItem())) {
            use(mc, InteractionHand.OFF_HAND);
            return;
        }
        for (int i = 0; i < 9; i++) {
            if (usable(mc, mc.player.getInventory().getItem(i))) {
                oldSlot = mc.player.getInventory().getSelectedSlot();
                mc.player.getInventory().setSelectedSlot(i);
                use(mc, InteractionHand.MAIN_HAND);
                return;
            }
        }
    }

    private static boolean usable(Minecraft mc, ItemStack stack) {
        return stack.is(Items.WIND_CHARGE) && !mc.player.getCooldowns().isOnCooldown(stack);
    }

    private static void use(Minecraft mc, InteractionHand hand) {
        mc.gameMode.useItem(mc.player, hand);
        mc.player.swing(hand);
    }
}
