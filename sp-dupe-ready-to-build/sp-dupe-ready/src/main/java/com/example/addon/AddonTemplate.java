package com.example.addon;

import com.example.addon.modules.SingleplayerDupe;
import com.mojang.logging.LogUtils;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;

public class AddonTemplate extends MeteorAddon {
    public static final Logger LOG = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        LOG.info("Initializing SP Dupe addon");
        Modules.get().add(new SingleplayerDupe());
    }

    @Override
    public void onRegisterCategories() {
        // Uses Meteor's built-in Player category.
    }

    @Override
    public String getPackage() {
        return "com.example.addon";
    }
}
