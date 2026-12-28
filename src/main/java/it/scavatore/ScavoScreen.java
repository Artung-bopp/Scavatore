package it.scavatore;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

public class ScavoScreen extends Screen {
    private final Scavo scavo;
    private final EditBox[] campi = new EditBox[6];
    private EditBox blocco;
    private String errore = "";

    public ScavoScreen(Scavo scavo) {
        super(Component.literal("Scavatore"));
        this.scavo = scavo;
    }

    @Override
    protected void init() {
        BlockPos p = minecraft.player.blockPosition();
        int[] valori = { p.getX(), p.getY(), p.getZ(), p.getX(), p.getY(), p.getZ() };
        String[] nomi = { "X1", "Y1", "Z1", "X2", "Y2", "Z2" };
        for (int i = 0; i < 6; i++) {
            campi[i] = new EditBox(font, width / 2 - 100 + (i % 3) * 70, i < 3 ? 60 : 100,
                    60, 20, Component.literal(nomi[i]));
            campi[i].setValue(String.valueOf(valori[i]));
            addRenderableWidget(campi[i]);
        }
        blocco = new EditBox(font, width / 2 - 100, 140, 200, 20, Component.literal("Blocco"));
        blocco.setMaxLength(100);
        blocco.setValue("minecraft:stone");
        addRenderableWidget(blocco);
        addRenderableWidget(Button.builder(Component.literal("Inizia"), b -> inizia())
                .bounds(width / 2 - 100, 170, 95, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Annulla"), b -> onClose())
                .bounds(width / 2 + 5, 170, 95, 20).build());
    }

    private void inizia() {
        int[] v = new int[6];
        try {
            for (int i = 0; i < 6; i++) {
                v[i] = Integer.parseInt(campi[i].getValue().trim());
            }
        } catch (NumberFormatException e) {
            errore = "Le coordinate devono essere numeri interi";
            return;
        }
        String nome = blocco.getValue().trim();
        Block scelto = null;
        if (!nome.equals("*")) {
            Identifier id = Identifier.tryParse(nome);
            scelto = id == null ? null : BuiltInRegistries.BLOCK.getOptional(id).orElse(null);
            if (scelto == null) {
                errore = "Blocco sconosciuto: " + nome;
                return;
            }
        }
        long volume = (Math.abs((long) v[0] - v[3]) + 1)
                * (Math.abs((long) v[1] - v[4]) + 1)
                * (Math.abs((long) v[2] - v[5]) + 1);
        if (volume > 200000L) {
            errore = "Area troppo grande (massimo 200000 blocchi)";
            return;
        }
        scavo.avvia(new BlockPos(v[0], v[1], v[2]), new BlockPos(v[3], v[4], v[5]), scelto);
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = width / 2 - 100;
        g.drawString(font, "Angolo 1 (X Y Z)", x, 48, -1, true);
        g.drawString(font, "Angolo opposto (X Y Z)", x, 88, -1, true);
        g.drawString(font, "Blocco (* = tutti)", x, 128, -1, true);
        g.drawString(font, errore, x, 196, 0xFFFF5555, true);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
