package com.aetherium.arcana.client;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.GolemStatusSyncPayload;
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
public class ClientGolemStatusManager {

    private static final Map<Integer, GolemClientEntry> ENTRIES = new ConcurrentHashMap<>();

    public static class GolemClientEntry {
        public final int entityId;
        public int exoTicks;

        GolemClientEntry(int entityId, int exoTicks) {
            this.entityId = entityId;
            this.exoTicks = exoTicks;
        }
    }

    public static void handleSync(GolemStatusSyncPayload p) {
        if (p.exoArmorTicks() <= 0) ENTRIES.remove(p.entityId());
        else ENTRIES.put(p.entityId(), new GolemClientEntry(p.entityId(), p.exoArmorTicks()));
    }

    public static Collection<GolemClientEntry> getAll() {
        return ENTRIES.values();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { ENTRIES.clear(); return; }
        if (mc.isPaused() || ENTRIES.isEmpty()) return;

        Iterator<Map.Entry<Integer, GolemClientEntry>> it = ENTRIES.entrySet().iterator();
        while (it.hasNext()) {
            GolemClientEntry e = it.next().getValue();
            e.exoTicks--;
            Entity ent = mc.level.getEntity(e.entityId);
            if (e.exoTicks <= 0 || !(ent instanceof LivingEntity living) || !living.isAlive()) {
                it.remove();
            }
        }
    }
}
