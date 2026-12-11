package com.obsidian.client.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public final class ArmorWidget extends HudWidget {
    private static final int ROW_HEIGHT = 11;
    private final String[] armorRows = {"Armor", "—", "—", "—", "—"};
    private long lastUpdateTick = -10L;

    public ArmorWidget() {
        super("armor", "Armor Status", 12, 132, 0xD2A8BE);
    }

    @Override
    public int width() {
        return 118;
    }

    @Override
    public int height() {
        return ROW_HEIGHT * armorRows.length;
    }

    @Override
    public void tick(MinecraftClient client, long tick) {
        if (tick - lastUpdateTick < 10) {
            return;
        }
        lastUpdateTick = tick;
        armorRows[0] = "Armor status";
        if (client.player == null) {
            for (int index = 1; index < armorRows.length; index++) {
                armorRows[index] = "—";
            }
            return;
        }

        int index = 1;
        for (ItemStack stack : client.player.getArmorItems()) {
            if (index == armorRows.length) {
                break;
            }
            if (stack.isEmpty()) {
                armorRows[index++] = "—";
                continue;
            }
            String name = stack.getName().getString();
            if (name.length() > 11) {
                name = name.substring(0, 10) + "…";
            }
            if (stack.isDamageable()) {
                int durability = (stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage();
                armorRows[index++] = name + "  " + durability + "%";
            } else {
                armorRows[index++] = name;
            }
        }
        while (index < armorRows.length) {
            armorRows[index++] = "—";
        }
    }

    @Override
    public void render(DrawContext context, MinecraftClient client) {
        drawPanel(context);
        for (int index = 0; index < armorRows.length; index++) {
            drawText(context, client, armorRows[index], 3, index * ROW_HEIGHT + 1);
        }
    }
}
