package it.scavatore;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class ScavatoreMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping tasto = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.scavatore.apri", InputConstants.Type.KEYSYM, 78, KeyMapping.Category.MISC));
        Scavo scavo = new Scavo();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (tasto.consumeClick()) {
                if (scavo.attivo()) {
                    scavo.ferma(mc, "Scavo fermato");
                } else if (mc.player != null) {
                    mc.setScreen(new ScavoScreen(scavo));
                }
            }
            scavo.tick(mc);
        });

        // Ruota la visuale a ogni frame
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("scavatore", "visuale"),
                (grafica, delta) -> scavo.ruota(Minecraft.getInstance()));
    }
}
