package it.scavatore;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class Scavo {
    private BlockPos min;
    private BlockPos max;
    private BlockPos bersaglio;
    private Block scelto;
    private boolean attivo;
    private int fermoDa;
    private long ultimoFrame;
    private final Set<BlockPos> saltati = new HashSet<>();

    public boolean attivo() {
        return attivo;
    }

    public void avvia(BlockPos a, BlockPos b, Block blocco) {
        min = BlockPos.min(a, b);
        max = BlockPos.max(a, b);
        scelto = blocco;
        bersaglio = null;
        saltati.clear();
        fermoDa = 0;
        ultimoFrame = System.nanoTime();
        attivo = true;
    }

    public void ferma(Minecraft mc, String messaggio) {
        attivo = false;
        rilascia(mc);
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal(messaggio), true);
        }
    }

    private void rilascia(Minecraft mc) {
        mc.options.keyUp.setDown(false);
        mc.options.keyJump.setDown(false);
        mc.options.keyAttack.setDown(false);
    }

    public void tick(Minecraft mc) {
        if (!attivo) return;
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            attivo = false;
            rilascia(mc);
            return;
        }
        if (mc.screen != null) {
            rilascia(mc);
            return;
        }
        if (player.getHealth() <= 8.0F) {
            ferma(mc, "Vita bassa: scavo fermato");
            return;
        }
        Level level = mc.level;
        if (bersaglio == null || !daScavare(level, bersaglio)) {
            bersaglio = cerca(level, player);
            fermoDa = 0;
            if (bersaglio == null) {
                ferma(mc, "Finito. Blocchi saltati: " + saltati.size());
                return;
            }
        }
        Vec3 occhi = player.getEyePosition();
        Vec3 centro = Vec3.atCenterOf(bersaglio);
        double distanza = Math.hypot(centro.x - occhi.x, centro.z - occhi.z);

        boolean colpisci = false;
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos mirato = hit.getBlockPos();
            colpisci = dentro(mirato) && sicuro(level, mirato)
                    && (mirato.equals(bersaglio) || occhi.distanceTo(centro) < 5.5);
        }
        mc.options.keyAttack.setDown(colpisci);

        float scarto = Math.abs(Mth.wrapDegrees(yawVerso(occhi, centro) - player.getYRot()));
        boolean avanza = distanza > 1.6 && scarto < 30.0F && passoSicuro(level, player);
        mc.options.keyUp.setDown(avanza);
        mc.options.keyJump.setDown(avanza && player.horizontalCollision && player.onGround());

        fermoDa = colpisci ? 0 : fermoDa + 1;
        if (fermoDa > 120) {
            saltati.add(bersaglio);
            bersaglio = null;
        }
    }

    public void ruota(Minecraft mc) {
        long ora = System.nanoTime();
        float dt = Math.min((ora - ultimoFrame) / 1.0E9F, 0.05F);
        ultimoFrame = ora;
        LocalPlayer player = mc.player;
        if (!attivo || bersaglio == null || player == null || mc.screen != null) return;

        Vec3 occhi = player.getEyePosition();
        Vec3 centro = Vec3.atCenterOf(bersaglio);
        double distanza = Math.hypot(centro.x - occhi.x, centro.z - occhi.z);
        float yaw = distanza < 0.3 ? player.getYRot() : yawVerso(occhi, centro);
        float pitch = (float) -Math.toDegrees(Math.atan2(centro.y - occhi.y, distanza));
        float fattore = 1.0F - (float) Math.exp(-7.0F * dt);
        float limite = 180.0F * dt;
        float nuovoYaw = player.getYRot()
                + Mth.clamp(Mth.wrapDegrees(yaw - player.getYRot()) * fattore, -limite, limite);
        float nuovoPitch = player.getXRot()
                + Mth.clamp((pitch - player.getXRot()) * fattore, -limite, limite);
        player.setYRot(nuovoYaw);
        player.setXRot(nuovoPitch);
        player.yRotO = nuovoYaw;
        player.xRotO = nuovoPitch;
    }

    private static float yawVerso(Vec3 da, Vec3 a) {
        return (float) Math.toDegrees(Math.atan2(a.z - da.z, a.x - da.x)) - 90.0F;
    }

    private boolean dentro(BlockPos p) {
        return p.getX() >= min.getX() && p.getX() <= max.getX()
                && p.getY() >= min.getY() && p.getY() <= max.getY()
                && p.getZ() >= min.getZ() && p.getZ() <= max.getZ();
    }

    private boolean sicuro(Level level, BlockPos p) {
        BlockState stato = level.getBlockState(p);
        if (stato.isAir() || !stato.getFluidState().isEmpty() || stato.getDestroySpeed(level, p) < 0.0F) {
            return false;
        }
        for (Direction d : Direction.values()) {
            if (level.getBlockState(p.relative(d)).is(Blocks.LAVA)) return false;
        }
        return true;
    }

    private boolean daScavare(Level level, BlockPos p) {
        return !saltati.contains(p) && sicuro(level, p)
                && (scelto == null || level.getBlockState(p).is(scelto));
    }

    private BlockPos cerca(Level level, LocalPlayer player) {
        BlockPos migliore = null;
        double minima = Double.MAX_VALUE;
        for (int y = max.getY(); y >= min.getY() && migliore == null; y--) {
            for (BlockPos p : BlockPos.betweenClosed(min.getX(), y, min.getZ(), max.getX(), y, max.getZ())) {
                if (!daScavare(level, p)) continue;
                double d = p.distToCenterSqr(player.position());
                if (d < minima) {
                    minima = d;
                    migliore = p.immutable();
                }
            }
        }
        return migliore;
    }

    private boolean passoSicuro(Level level, LocalPlayer player) {
        double angolo = Math.toRadians(player.getYRot());
        BlockPos avanti = BlockPos.containing(player.getX() - Math.sin(angolo) * 0.8,
                player.getY(), player.getZ() + Math.cos(angolo) * 0.8);
        for (int i = 0; i <= 3; i++) {
            BlockState stato = level.getBlockState(avanti.below(i));
            if (stato.is(Blocks.LAVA)) return false;
            if (!stato.isAir()) return true;
        }
        return false;
    }
}
