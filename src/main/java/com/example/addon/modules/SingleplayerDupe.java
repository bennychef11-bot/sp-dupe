package com.example.addon.modules;

import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/**
 * Singleplayer-only dupe button.
 * Press the keybind -> the integrated server gives you copies of the item in your main hand.
 * Does nothing (and says so) on multiplayer servers.
 */
public class SingleplayerDupe extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> copies = sgGeneral.add(new IntSetting.Builder()
        .name("copies")
        .description("How many extra copies of the held stack to add per press.")
        .defaultValue(1)
        .min(1)
        .sliderRange(1, 36)
        .build()
    );

    private final Setting<Boolean> topUp = sgGeneral.add(new BoolSetting.Builder()
        .name("top-up-to-max")
        .description("Instead of adding copies, fill the held stack up to its max stack size.")
        .defaultValue(false)
        .build()
    );

    @SuppressWarnings("unused")
    private final Setting<Keybind> dupeKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("dupe-key")
        .description("Press to duplicate the item in your main hand. Module must be enabled.")
        .defaultValue(Keybind.none())
        .action(this::dupe)
        .build()
    );

    public SingleplayerDupe() {
        super(Categories.Player, "sp-dupe", "Singleplayer only: duplicates your held item with a keybind.");
    }

    private void dupe() {
        if (!isActive() || mc.player == null) return;

        IntegratedServer server = Utils.getSingleplayerServer();
        if (server == null) {
            error("Singleplayer only - no integrated server found.");
            return;
        }

        if (mc.player.getMainHandItem().isEmpty()) {
            warning("Hold an item first.");
            return;
        }

        final UUID id = mc.player.getUUID();
        final int count = copies.get();
        final boolean fill = topUp.get();

        // Inventory changes must happen on the server thread, otherwise the
        // client just desyncs and the "dupe" vanishes on the next sync.
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(id);
            if (sp == null) return;

            ItemStack held = sp.getMainHandItem();
            if (held.isEmpty()) return;

            if (fill) {
                held.setCount(held.getMaxStackSize());
                return;
            }

            for (int i = 0; i < count; i++) {
                ItemStack copy = held.copy(); // copy() keeps enchants, names, NBT/components
                sp.getInventory().add(copy);
                if (!copy.isEmpty()) sp.drop(copy, false); // inventory full -> drop leftovers
            }
        });
    }
}
