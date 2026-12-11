package com.obsidian.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ObsidianClient implements ClientModInitializer {
    public static final String MOD_ID = "obsidian-client";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        LOGGER.info("Obsidian Client {} initialized", MOD_ID);
    }
}
