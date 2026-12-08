package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.SlimeStatusSyncPayload;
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
public class ClientSlimeStatusManager {

    private static final Map<Integer, SlimeStatusEntry> ENTRIES = new ConcurrentHashMap<>();

    public static class SlimeStatusEntry {
        public final int entityId;
        public int gluedTicks;
        public int parasiteTicks;
        public int parasiteCount;

        SlimeStatusEntry(int entityId, int gluedTicks, int parasiteTicks, int parasiteCount) {
            this.entityId = entityId;
            this.gluedTicks = gluedTicks;
            this.parasiteTicks = parasiteTicks;
            this.parasiteCount = parasiteCount;
        }
    }

    public static void handleSync(SlimeStatusSyncPayload p) {
        if (p.gluedTicks() <= 0 && p.parasiteTicks() <= 0) {
            ENTRIES.remove(p.entityId());
        } else {
            ENTRIES.put(p.entityId(), new SlimeStatusEntry(
                    p.entityId(), p.gluedTicks(), p.parasiteTicks(), p.parasiteCount()));
        }
    }

    public static Collection<SlimeStatusEntry> getAll() {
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

        Iterator<Map.Entry<Integer, SlimeStatusEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            SlimeStatusEntry e = it.next().getValue();
            if (e.gluedTicks > 0) e.gluedTicks--;
            if (e.parasiteTicks > 0) e.parasiteTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if ((e.gluedTicks <= 0 && e.parasiteTicks <= 0) || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
            }
        }
    }
}
