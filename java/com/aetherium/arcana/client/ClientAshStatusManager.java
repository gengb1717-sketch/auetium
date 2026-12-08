package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.AshStatusSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class ClientAshStatusManager {

    private static final Map<Integer, AshClientEntry> ENTRIES = new ConcurrentHashMap<>();

    public static class AshClientEntry {
        public final int entityId;
        public int markTicks;
        public int rebirthTicks;

        AshClientEntry(int entityId, int markTicks, int rebirthTicks) {
            this.entityId = entityId;
            this.markTicks = markTicks;
            this.rebirthTicks = rebirthTicks;
        }
    }

    public static void handleSync(AshStatusSyncPayload p) {
        if (p.markTicks() <= 0 && p.rebirthTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new AshClientEntry(p.entityId(), p.markTicks(), p.rebirthTicks()));
        }
    }

    public static Collection<AshClientEntry> getAll() {
        return ENTRIES.values();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            ENTRIES.clear();
            return;
        }
        if (mc.isPaused() || ENTRIES.isEmpty()) return;

        Iterator<Map.Entry<Integer, AshClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            AshClientEntry e = it.next().getValue();
            if (e.markTicks > 0) e.markTicks--;
            if (e.rebirthTicks > 0) e.rebirthTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.markTicks <= 0 && e.rebirthTicks <= 0) || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
            }
        }
    }
}
