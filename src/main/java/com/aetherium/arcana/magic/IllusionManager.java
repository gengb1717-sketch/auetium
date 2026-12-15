package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.IllusionStatusSyncPayload;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Уникальные ментальные и иллюзорные механики Школы Иллюзий (v0.22.1):
 * 1. Затуманивание Разума (Haze): слепота + растерянность + +30% входящего пси-урона (БЕЗ прямого урона).
 * 2. Психический Сон (Dream Slumber): гипнотическое усыпление — следующий удар наносит x1.75 Кошмарный Крит!
 * 3. Психическая Клетка Ужаса (Psychic Cage): подменяет восприятие — жертва видит вокруг пылающую бездну
 *    и смертельные шипы, в панике отшатывается назад при попытке выйти и получает откат атак!
 * 4. Галлюцинация/Безумие (Madness): мобы сходят с ума и атакуют друг друга!
 * 5. Парадокс Тессеракта (Paradox): меняет управление, качает врагов из стороны в сторону и сам поворачивает их головы!
 * 6. Призрачная Невидимость (Stealth): сбрасывает агр всех мобов вокруг + +40% Засадный Крит!
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class IllusionManager {

    private static final Map<UUID, TimedEntry> HAZED = new HashMap<>();
    private static final Map<UUID, DreamEntry> SLEEPING = new HashMap<>();
    private static final Map<UUID, CageEntry> CAGED = new HashMap<>();
    private static final Map<UUID, MadnessEntry> MADNESS = new HashMap<>();
    private static final Map<UUID, TimedEntry> STEALTH = new HashMap<>();
    private static final Map<UUID, ParadoxEntry> PARADOX = new HashMap<>();

    private static class TimedEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;

        TimedEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class DreamEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final boolean prevNoAi;
        int ticksLeft;
        int graceTicks = 4;

        DreamEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.prevNoAi = (entity instanceof Mob mob) && mob.isNoAi();
            this.ticksLeft = ticksLeft;
        }
    }

    private static class CageEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        final double anchorX, anchorY, anchorZ;
        int ticksLeft;
        int warnCooldown = 0;

        CageEntry(ServerLevel level, LivingEntity entity, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.anchorX = entity.getX();
            this.anchorY = entity.getY();
            this.anchorZ = entity.getZ();
            this.ticksLeft = ticksLeft;
        }
    }

    private static class MadnessEntry {
        final ServerLevel level;
        final LivingEntity entity;
        final UUID casterId;
        int ticksLeft;

        MadnessEntry(ServerLevel level, LivingEntity entity, UUID casterId, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.casterId = casterId;
            this.ticksLeft = ticksLeft;
        }
    }

    private static class ParadoxEntry {
        final ServerLevel level;
        final LivingEntity entity;
        int ticksLeft;
        int age = 0;

        ParadoxEntry(ServerLevel level, LivingEntity entity, int ticksLeft) {
            this.level = level;
            this.entity = entity;
            this.ticksLeft = ticksLeft;
        }
    }

    public static boolean isHazed(LivingEntity entity) {
        return HAZED.containsKey(entity.getUUID());
    }

    public static boolean isDreamSleeping(LivingEntity entity) {
        return SLEEPING.containsKey(entity.getUUID());
    }

    public static boolean isCaged(LivingEntity entity) {
        return CAGED.containsKey(entity.getUUID());
    }

    public static boolean isParadoxed(LivingEntity entity) {
        return PARADOX.containsKey(entity.getUUID());
    }

    public static boolean isAfflicted(LivingEntity entity) {
        UUID id = entity.getUUID();
        return HAZED.containsKey(id) || SLEEPING.containsKey(id) || CAGED.containsKey(id)
                || MADNESS.containsKey(id) || PARADOX.containsKey(id);
    }

    public static boolean consumeStealthAmbush(ServerLevel level, LivingEntity caster) {
        TimedEntry rem = STEALTH.remove(caster.getUUID());
        if (rem != null) {
            caster.removeEffect(MobEffects.INVISIBILITY);
            sync(level, caster);
            return true;
        }
        return false;
    }

    public static void applyStealth(ServerLevel level, LivingEntity caster, int durationTicks) {
        if (!caster.isAlive() || durationTicks <= 0) return;
        TimedEntry cur = STEALTH.get(caster.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else STEALTH.put(caster.getUUID(), new TimedEntry(level, caster, durationTicks));

        caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, durationTicks + 4, 0, false, false));
        caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, durationTicks + 4, 1, false, false));

        for (Mob mob : level.getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(22.0))) {
            if (mob.getTarget() != null && mob.getTarget().getUUID().equals(caster.getUUID())) {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
        }
        sync(level, caster);
    }

    public static void applyMindHaze(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        TimedEntry cur = HAZED.get(entity.getUUID());
        if (cur != null) cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        else HAZED.put(entity.getUUID(), new TimedEntry(level, entity, durationTicks));

        entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, Math.min(durationTicks, 80), 0, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, Math.min(durationTicks, 100), 0, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 0, false, false));
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(durationTicks, 70), 0, false, false));
        if (entity instanceof Mob mob) {
            mob.setTarget(null);
        }
        sync(level, entity);
    }

    public static void applyHypnoticSleep(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        DreamEntry existing = SLEEPING.get(entity.getUUID());
        if (existing != null) {
            existing.ticksLeft = Math.max(existing.ticksLeft, durationTicks);
            sync(level, entity);
            return;
        }
        DreamEntry entry = new DreamEntry(level, entity, durationTicks);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
            mob.setTarget(null);
            mob.getNavigation().stop();
        } else {
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, durationTicks, 4, false, false));
            entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, durationTicks, 0, false, false));
        }
        entity.setDeltaMovement(Vec3.ZERO);
        entity.setXRot(38.0f);
        SLEEPING.put(entity.getUUID(), entry);
        applyMindHaze(level, entity, durationTicks + 40);
        sync(level, entity);
    }

    public static boolean consumeDreamForNightmareCrit(ServerLevel level, LivingEntity entity) {
        DreamEntry entry = SLEEPING.remove(entity.getUUID());
        if (entry == null) return false;
        restoreDream(entry, true);
        return true;
    }

    private static void restoreDream(DreamEntry entry, boolean nightmareBurst) {
        LivingEntity entity = entry.entity;
        if (entity instanceof Mob mob) {
            mob.setNoAi(entry.prevNoAi);
        }
        sync(entry.level, entity);
        if (nightmareBurst) {
            Vec3 p = entity.position().add(0, entity.getBbHeight() * 0.6, 0);
            entry.level.playSound(null, p.x, p.y, p.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15f, 1.45f);
            PacketDistributor.sendToPlayersNear(entry.level, null, p.x, p.y, p.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, p.x, p.y, p.z, 1, 1, 0, 1.65f));
        }
    }

    public static void applyPsychicCage(ServerLevel level, LivingEntity entity, UUID casterId, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        CageEntry existing = CAGED.get(entity.getUUID());
        if (existing != null) {
            existing.ticksLeft = Math.max(existing.ticksLeft, durationTicks);
        } else {
            CAGED.put(entity.getUUID(), new CageEntry(level, entity, casterId, durationTicks));
        }
        entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, durationTicks, 1, false, false));
        entity.setDeltaMovement(Vec3.ZERO);
        entity.hurtMarked = true;
        if (entity instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        } else if (entity instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.literal("⚠ Вокруг вас разверзлась пылающая бездна! Ужас сковывает шаги...")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        applyMindHaze(level, entity, durationTicks + 40);
        sync(level, entity);
    }

    public static void applyMindMadness(ServerLevel level, LivingEntity entity, UUID casterId, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        MADNESS.put(entity.getUUID(), new MadnessEntry(level, entity, casterId, durationTicks));
        applyMindHaze(level, entity, durationTicks + 30);
        sync(level, entity);
    }

    public static void applyParadox(ServerLevel level, LivingEntity entity, int durationTicks) {
        if (!entity.isAlive() || durationTicks <= 0) return;
        ParadoxEntry cur = PARADOX.get(entity.getUUID());
        if (cur != null) {
            cur.ticksLeft = Math.max(cur.ticksLeft, durationTicks);
        } else {
            PARADOX.put(entity.getUUID(), new ParadoxEntry(level, entity, durationTicks));
            if (entity instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.literal("✦ ПАРАДОКС ТЕССЕРАКТА! Ваше восприятие и управление искажены!")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
        sync(level, entity);
    }

    private static void sync(ServerLevel level, LivingEntity entity) {
        TimedEntry h = HAZED.get(entity.getUUID());
        DreamEntry d = SLEEPING.get(entity.getUUID());
        CageEntry c = CAGED.get(entity.getUUID());
        TimedEntry s = STEALTH.get(entity.getUUID());
        ParadoxEntry px = PARADOX.get(entity.getUUID());
        PacketDistributor.sendToPlayersNear(level, null, entity.getX(), entity.getY(), entity.getZ(), 96.0,
                new IllusionStatusSyncPayload(entity.getId(),
                        h != null ? h.ticksLeft : 0,
                        d != null ? d.ticksLeft : 0,
                        c != null ? c.ticksLeft : 0,
                        s != null ? s.ticksLeft : 0,
                        px != null ? px.ticksLeft : 0));
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();

        DreamEntry dream = SLEEPING.get(victim.getUUID());
        if (dream != null && dream.graceTicks <= 0 && event.getAmount() > 0.25f) {
            SLEEPING.remove(victim.getUUID());
            event.setAmount(event.getAmount() * 1.55f);
            restoreDream(dream, true);
        }

        if (event.getSource().getEntity() instanceof LivingEntity attacker && CAGED.containsKey(attacker.getUUID())) {
            CageEntry cage = CAGED.get(attacker.getUUID());
            if (cage != null && event.getAmount() > 0.4f) {
                event.setAmount(event.getAmount() * 0.40f);
                attacker.hurt(cage.level.damageSources().magic(), Math.max(3.5f, event.getAmount() * 0.85f));
                Vec3 ap = attacker.position().add(0, attacker.getBbHeight() * 0.55, 0);
                cage.level.playSound(null, ap.x, ap.y, ap.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.9f, 1.55f);
                PacketDistributor.sendToPlayersNear(cage.level, null, ap.x, ap.y, ap.z, 96.0,
                        new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, ap.x, ap.y, ap.z, 0, 1, 0, 1.0f));
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity e = event.getEntity();
        TimedEntry h = HAZED.remove(e.getUUID());
        DreamEntry d = SLEEPING.remove(e.getUUID());
        CageEntry c = CAGED.remove(e.getUUID());
        MadnessEntry m = MADNESS.remove(e.getUUID());
        TimedEntry s = STEALTH.remove(e.getUUID());
        ParadoxEntry px = PARADOX.remove(e.getUUID());
        if (d != null) restoreDream(d, false);
        ServerLevel lvl = h != null ? h.level : (d != null ? d.level : (c != null ? c.level : (m != null ? m.level : (s != null ? s.level : (px != null ? px.level : null)))));
        if (lvl != null) sync(lvl, e);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        // 1. Затуманивание Разума
        if (!HAZED.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = HAZED.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry t = it.next().getValue();
                if (!t.entity.isAlive() || t.entity.isRemoved()) { it.remove(); continue; }
                t.ticksLeft--;
                if (t.ticksLeft <= 0) { it.remove(); sync(t.level, t.entity); }
                else if (t.ticksLeft % 20 == 0) sync(t.level, t.entity);
            }
        }

        // 2. Психический Сон
        if (!SLEEPING.isEmpty()) {
            Iterator<Map.Entry<UUID, DreamEntry>> it = SLEEPING.entrySet().iterator();
            while (it.hasNext()) {
                DreamEntry d = it.next().getValue();
                LivingEntity ent = d.entity;
                if (!ent.isAlive() || ent.isRemoved()) {
                    it.remove();
                    restoreDream(d, false);
                    continue;
                }
                if (d.graceTicks > 0) d.graceTicks--;
                d.ticksLeft--;
                if (d.ticksLeft <= 0) {
                    it.remove();
                    restoreDream(d, false);
                    continue;
                }
                if (ent instanceof Mob mob) {
                    mob.setTarget(null);
                    Vec3 v = ent.getDeltaMovement();
                    ent.setDeltaMovement(v.x * 0.45, Math.max(-0.14, v.y * 0.8), v.z * 0.45);
                    ent.setXRot(38.0f);
                    ent.xRotO = 38.0f;
                    ent.hurtMarked = true;
                }
                if (d.ticksLeft % 15 == 0) sync(d.level, ent);
            }
        }

        // 3. Психическая Клетка Ужаса (жертва видит вокруг смертельную угрозу и в панике не может выйти!)
        if (!CAGED.isEmpty()) {
            Iterator<Map.Entry<UUID, CageEntry>> it = CAGED.entrySet().iterator();
            while (it.hasNext()) {
                CageEntry c = it.next().getValue();
                LivingEntity ent = c.entity;
                if (!ent.isAlive() || ent.isRemoved()) { it.remove(); continue; }
                c.ticksLeft--;
                if (c.warnCooldown > 0) c.warnCooldown--;

                if (c.ticksLeft <= 0) {
                    it.remove();
                    sync(c.level, ent);
                    Vec3 p = ent.position().add(0, ent.getBbHeight() * 0.55, 0);
                    c.level.playSound(null, p.x, p.y, p.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.15f, 1.35f);
                    PacketDistributor.sendToPlayersNear(c.level, null, p.x, p.y, p.z, 96.0,
                            new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, p.x, p.y, p.z, 1, 1, 0, 1.55f));
                    ServerPlayer caster = c.level.getServer().getPlayerList().getPlayer(c.casterId);
                    float mult = caster != null ? WizardProgressionManager.getEffectiveDamageMultiplier(caster) : 1.0f;
                    ent.hurt(c.level.damageSources().magic(), 6.5f * mult);
                    continue;
                }

                // Мобы в панике озираются на иллюзорное пламя вокруг и не могут атаковать!
                if (ent instanceof Mob mob) {
                    mob.setTarget(null);
                    mob.getNavigation().stop();
                    if (c.ticksLeft % 7 == 0) {
                        float panicYaw = (float) ((c.ticksLeft * 53 + mob.getId() * 29) % 360);
                        mob.setYHeadRot(panicYaw);
                        mob.setYRot(panicYaw);
                        mob.setXRot(12.0f + ((c.ticksLeft % 3) * 8.0f));
                    }
                }

                // Если жертва пытается переступить границу островка ужаса (радиус 1.45 бл.) -> её в страхе отшатывает назад!
                double dx = ent.getX() - c.anchorX;
                double dz = ent.getZ() - c.anchorZ;
                double distSq = dx * dx + dz * dz;
                if (distSq > 2.10) {
                    double dist = Math.sqrt(distSq);
                    double nx = -dx / dist;
                    double nz = -dz / dist;
                    ent.setPos(c.anchorX + (dx / dist) * 1.10, ent.getY(), c.anchorZ + (dz / dist) * 1.10);
                    ent.setDeltaMovement(nx * 0.42, 0.14, nz * 0.42);
                    ent.hurtMarked = true;

                    if (c.warnCooldown <= 0) {
                        c.warnCooldown = 18;
                        c.level.playSound(null, ent.getX(), ent.getY() + 1.0, ent.getZ(),
                                SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 0.85f, 1.35f);
                        if (ent instanceof ServerPlayer sp) {
                            sp.displayClientMessage(
                                    Component.literal("⚠ Иллюзия пламени и шипов отбросила вас назад в ужасе!")
                                            .withStyle(ChatFormatting.RED), true);
                        }
                    }
                }
                if (c.ticksLeft % 15 == 0) sync(c.level, ent);
            }
        }

        // 4. Галлюцинация / Безумие (мобы атакуют друг друга или в растерянности крутят головой!)
        if (!MADNESS.isEmpty()) {
            Iterator<Map.Entry<UUID, MadnessEntry>> it = MADNESS.entrySet().iterator();
            while (it.hasNext()) {
                MadnessEntry m = it.next().getValue();
                if (!m.entity.isAlive() || m.entity.isRemoved()) { it.remove(); continue; }
                m.ticksLeft--;
                if (m.ticksLeft <= 0) { it.remove(); continue; }
                if (m.entity instanceof Mob mob && m.ticksLeft % 6 == 0) {
                    LivingEntity rival = m.level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(10.0, 4.0, 10.0),
                                    e -> e.isAlive() && e != mob && !e.getUUID().equals(m.casterId))
                            .stream()
                            .min(Comparator.comparingDouble(mob::distanceToSqr))
                            .orElse(null);
                    if (rival != null) {
                        mob.setTarget(rival);
                        mob.setLastHurtByMob(rival);
                        mob.getNavigation().moveTo(rival, 1.18);
                        if (mob.distanceTo(rival) <= 2.4 && m.ticksLeft % 18 == 0) {
                            mob.swing(InteractionHand.MAIN_HAND);
                            rival.hurt(m.level.damageSources().mobAttack(mob), 4.5f);
                            Vec3 rp = rival.position().add(0, rival.getBbHeight() * 0.55, 0);
                            PacketDistributor.sendToPlayersNear(m.level, null, rp.x, rp.y, rp.z, 96.0,
                                    new VfxPayload(VfxPayload.TYPE_ILLUSION_BURST, rp.x, rp.y, rp.z, 0, 1, 0, 0.85f));
                        }
                    } else if (m.ticksLeft % 12 == 0) {
                        // Если рядом нет других мобов — в тумане просто блуждает и крутит головой
                        float rndYaw = (float) ((m.ticksLeft * 71 + mob.getId() * 37) % 360);
                        mob.setYHeadRot(rndYaw);
                        mob.setYRot(rndYaw);
                    }
                }
            }
        }

        // 5. ПАРАДОКС ТЕССЕРАКТА (у мобов инвертируется ход, их качает из стороны в сторону и голова сама поворачивается!)
        if (!PARADOX.isEmpty()) {
            Iterator<Map.Entry<UUID, ParadoxEntry>> it = PARADOX.entrySet().iterator();
            while (it.hasNext()) {
                ParadoxEntry px = it.next().getValue();
                LivingEntity ent = px.entity;
                if (!ent.isAlive() || ent.isRemoved()) { it.remove(); continue; }
                px.ticksLeft--;
                px.age++;
                if (px.ticksLeft <= 0) {
                    it.remove();
                    sync(px.level, ent);
                    continue;
                }

                // Непроизвольная боковая качка из стороны в сторону!
                double swayAngle = px.age * 0.28 + ent.getId();
                double swayForce = Math.sin(swayAngle) * 0.085;
                double radYaw = Math.toRadians(ent.getYRot());
                double sideX = Math.cos(radYaw) * swayForce;
                double sideZ = Math.sin(radYaw) * swayForce;

                if (ent instanceof Mob mob) {
                    // У мобов сбивается направление движения и голова сама поворачивается в разные стороны!
                    if (px.age % 9 == 0) {
                        float spinDelta = (float) (Math.sin(px.age * 0.55 + mob.getId()) * 95.0);
                        float newYaw = (mob.getYRot() + spinDelta) % 360.0f;
                        float newPitch = (float) (Math.cos(px.age * 0.42 + mob.getId()) * 42.0);
                        mob.setYRot(newYaw);
                        mob.setYHeadRot(newYaw + 35.0f * (float) Math.sin(px.age * 0.8));
                        mob.setXRot(newPitch);
                        mob.setTarget(null);
                    }
                    Vec3 mv = mob.getDeltaMovement();
                    // Инвертируем/смещаем шаг моба + качаем его вбок!
                    if (px.age % 4 == 0) {
                        mob.setDeltaMovement(-mv.x * 0.55 + sideX * 2.2, mv.y, -mv.z * 0.55 + sideZ * 2.2);
                        mob.hurtMarked = true;
                    }
                } else if (ent instanceof ServerPlayer sp) {
                    // Игрокам добавляем мягкую физическую боковую качку (плюс клиентская инверсия управления, roll и поворот головы!)
                    if (px.age % 6 == 0) {
                        Vec3 mv = sp.getDeltaMovement();
                        sp.setDeltaMovement(mv.x + sideX * 0.65, mv.y, mv.z + sideZ * 0.65);
                        sp.hurtMarked = true;
                    }
                }

                if (px.ticksLeft % 15 == 0) {
                    sync(px.level, ent);
                }
            }
        }

        // 6. Иллюзорная Невидимость
        if (!STEALTH.isEmpty()) {
            Iterator<Map.Entry<UUID, TimedEntry>> it = STEALTH.entrySet().iterator();
            while (it.hasNext()) {
                TimedEntry s = it.next().getValue();
                if (!s.entity.isAlive() || s.entity.isRemoved()) { it.remove(); continue; }
                s.ticksLeft--;
                if (s.ticksLeft <= 0) {
                    it.remove();
                    sync(s.level, s.entity);
                } else if (s.ticksLeft % 15 == 0) {
                    sync(s.level, s.entity);
                }
            }
        }
    }
}
