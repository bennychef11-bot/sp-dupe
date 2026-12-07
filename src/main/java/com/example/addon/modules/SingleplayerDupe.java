package com.example.addon.modules;

import com.example.addon.AddonTemplate;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;
import java.util.concurrent.Executor;

import static meteordevelopment.meteorclient.MeteorClient.mc;

/**
 * Singleplayer-only dupe button.
 * Press the keybind -> the integrated server gives you copies of the item in your main hand.
 * Does nothing (and says so) on multiplayer servers.
 *
 * The server object is only touched through Executor + reflection so this addon
 * compiles even when the server class has supertypes missing from the build classpath.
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

        final Object server = mc.getSingleplayerServer();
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

        // Inventory changes must run on the server thread, otherwise the
        // client just desyncs and the "dupe" vanishes on the next sync.
        try {
            ((Executor) server).execute(() -> dupeOnServer(server, id, count, fill));
        } catch (Throwable t) {
            AddonTemplate.LOG.error("sp-dupe: could not schedule dupe on the server", t);
            error("Could not reach the integrated server (see log).");
        }
    }

    private void dupeOnServer(Object server, UUID id, int count, boolean fill) {
        try {
            Object playerList = server.getClass().getMethod("getPlayerList").invoke(server);
            Object found = playerList.getClass().getMethod("getPlayer", UUID.class).invoke(playerList, id);
            if (!(found instanceof ServerPlayer sp)) return;

            ItemStack held = sp.getMainHandItem();
            if (held.isEmpty()) return;

            if (fill) {
                held.setCount(held.getMaxStackSize());
                return;
            }

            for (int i = 0; i < count; i++) {
                ItemStack copy = held.copy(); // copy() keeps enchants, names, components
                sp.getInventory().add(copy);
                if (!copy.isEmpty()) sp.drop(copy, false); // inventory full -> drop leftovers
            }
        } catch (Throwable t) {
            AddonTemplate.LOG.error("sp-dupe: dupe failed on the server thread", t);
        }
    }
}
