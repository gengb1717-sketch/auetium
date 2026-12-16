package com.aetherium.arcana.magic;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.network.VfxPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Управляет карманным измерением «Астральный План» (aetherium:astral_plane):
 * - Компактная личная зона застройки: 21×21 блок по горизонтали, Y = 56..84 (уютное ограниченное святилище мага!)
 * - При первом входе генерирует красивый парящий астральный остров (15×15 из глубинного сланца, аметиста,
 *   чёрного камня, фонарей душ и хрустальных колонн по углам)
 * - Можно свободно строить, ломать, ставить Алтарь, Кузню, сундуки, кровати и декор внутри границ
 * - Защита от падения в пустоту и мягкое удержание внутри 21×21
 */
@EventBusSubscriber(modid = AetheriumMod.MODID, bus = EventBusSubscriber.Bus.GAME)
public class AstralPlaneManager {

    public static final ResourceKey<Level> ASTRAL_PLANE_KEY =
            ResourceKey.create(Registries.DIMENSION, AetheriumMod.id("astral_plane"));

    public static final int ISLAND_Y = 63;
    public static final int SPAWN_Y = 64;
    public static final int BUILD_HALF_SIZE = 10; // 21 x 21 блоков (-10..+10)
    public static final int MIN_BUILD_Y = 56;
    public static final int MAX_BUILD_Y = 84;

    public static boolean isInAstralPlane(Level level) {
        return level != null && level.dimension().equals(ASTRAL_PLANE_KEY);
    }

    public static boolean isInsidePocket(BlockPos pos, int centerX, int centerZ) {
        return Math.abs(pos.getX() - centerX) <= BUILD_HALF_SIZE
                && Math.abs(pos.getZ() - centerZ) <= BUILD_HALF_SIZE
                && pos.getY() >= MIN_BUILD_Y
                && pos.getY() <= MAX_BUILD_Y;
    }

    /**
     * Использование артефакта «Астральный Компас»:
     * - Из обычного мира / Незера / Энда -> телепорт в ваш личный Астральный План!
     * - Из Астрального Плана -> возврат в точную точку, откуда вы пришли!
     * - [Shift + ПКМ] внутри Астрального Плана -> возврат на центральный пьедестал острова.
     */
    public static boolean useAstralCompass(ServerLevel currentLevel, ServerPlayer player, Item item) {
        MinecraftServer server = currentLevel.getServer();
        AstralSanctuaryData data = AstralSanctuaryData.get(server);
        AstralSanctuaryData.PlayerSanctuary ps = data.getOrCreate(player.getUUID());

        // Запрещаем побег из Тюремного Измерения или временного Разлома Пустоты
        if (currentLevel.dimension().equals(VoidManager.VOID_REALM_KEY)
                || currentLevel.dimension().equals(RuneManager.PRISON_REALM_KEY)) {
            player.displayClientMessage(Component.literal("✦ Пространственная печать блокирует Астральный Компас!")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }

        // 1. Игрок УЖЕ внутри Астрального Плана
        if (isInAstralPlane(currentLevel)) {
            if (player.isShiftKeyDown()) {
                double sx = ps.centerX() + 0.5;
                double sz = ps.centerZ() + 0.5;
                player.teleportTo(currentLevel, sx, SPAWN_Y + 0.1, sz, player.getYRot(), player.getXRot());
                player.fallDistance = 0.0f;
                player.getCooldowns().addCooldown(item, 20);
                currentLevel.playSound(null, sx, SPAWN_Y + 1.0, sz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.35f);
                player.displayClientMessage(Component.literal("✦ Вы вернулись к центру вашего Астрального Святилища.")
                        .withStyle(ChatFormatting.AQUA), true);
                return true;
            }

            // Возвращаемся в исходный мир и точные координаты!
            ResourceLocation retLoc = ResourceLocation.tryParse(ps.returnDim);
            ServerLevel targetLevel = null;
            if (retLoc != null) {
                targetLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, retLoc));
            }
            if (targetLevel == null) {
                targetLevel = server.overworld();
            }

            Vec3 fromPos = player.position().add(0, 1.0, 0);
            PacketDistributor.sendToPlayersNear(currentLevel, null, fromPos.x, fromPos.y, fromPos.z, 96.0,
                    new VfxPayload(VfxPayload.TYPE_STAR_BURST, fromPos.x, fromPos.y, fromPos.z, 1, 1, 0, 1.65f));
            currentLevel.playSound(null, fromPos.x, fromPos.y, fromPos.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.05f, 1.20f);

            player.teleportTo(targetLevel, ps.returnX, ps.returnY, ps.returnZ, ps.returnYaw, ps.returnPitch);
            player.fallDistance = 0.0f;
            player.getCooldowns().addCooldown(item, 36);

            targetLevel.playSound(null, ps.returnX, ps.returnY + 1.0, ps.returnZ, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.25f, 1.25f);
            targetLevel.playSound(null, ps.returnX, ps.returnY + 1.0, ps.returnZ, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.95f, 1.15f);
            PacketDistributor.sendToPlayersNear(targetLevel, null, ps.returnX, ps.returnY + 1.0, ps.returnZ, 96.0,
                    new VfxPayload(VfxPayload.TYPE_STAR_BURST, ps.returnX, ps.returnY + 1.0, ps.returnZ, 1, 1, 0, 1.65f));
            player.displayClientMessage(Component.literal("✦ Вы вернулись из Астрального Плана в реальный мир.")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            return true;
        }

        // 2. Игрок в обычном мире -> переходим в его личный Астральный План!
        ServerLevel astralLevel = server.getLevel(ASTRAL_PLANE_KEY);
        if (astralLevel == null) {
            player.displayClientMessage(Component.literal("⚠ Астральный План доступен в новых мирах (пересоздайте мир или обновите датапаки)!")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }

        // Сохраняем точные координаты возврата!
        ps.returnDim = currentLevel.dimension().location().toString();
        ps.returnX = player.getX();
        ps.returnY = player.getY();
        ps.returnZ = player.getZ();
        ps.returnYaw = player.getYRot();
        ps.returnPitch = player.getXRot();

        if (!ps.generated) {
            generateAstralIsland(astralLevel, ps.centerX(), ps.centerZ());
            ps.generated = true;
        }
        data.markUpdated();

        Vec3 fromPos = player.position().add(0, 1.0, 0);
        currentLevel.playSound(null, fromPos.x, fromPos.y, fromPos.z, SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.55f, 1.55f);
        currentLevel.playSound(null, fromPos.x, fromPos.y, fromPos.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.35f, 1.10f);
        PacketDistributor.sendToPlayersNear(currentLevel, null, fromPos.x, fromPos.y, fromPos.z, 96.0,
                new VfxPayload(VfxPayload.TYPE_STAR_BURST, fromPos.x, fromPos.y, fromPos.z, 1, 1, 0, 1.85f));

        double destX = ps.centerX() + 0.5;
        double destZ = ps.centerZ() + 0.5;
        double destY = findSafeSpawnY(astralLevel, ps.centerX(), ps.centerZ());
        player.teleportTo(astralLevel, destX, destY, destZ, player.getYRot(), player.getXRot());
        player.fallDistance = 0.0f;
        player.getCooldowns().addCooldown(item, 36);

        astralLevel.playSound(null, destX, destY + 1.0, destZ, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.90f, 1.45f);
        astralLevel.playSound(null, destX, destY + 1.0, destZ, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.25f, 1.20f);
        PacketDistributor.sendToPlayersNear(astralLevel, null, destX, destY + 1.0, destZ, 96.0,
                new VfxPayload(VfxPayload.TYPE_STAR_BURST, destX, destY + 1.0, destZ, 1, 1, 0, 1.95f));
        player.displayClientMessage(Component.literal("✦ Добро пожаловать в Астральный План (21×21)! Стройте свободно • [ПКМ] — вернуться")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        return true;
    }

    private static double findSafeSpawnY(ServerLevel level, int cx, int cz) {
        for (int y = SPAWN_Y; y <= MAX_BUILD_Y - 2; y++) {
            BlockPos p1 = new BlockPos(cx, y, cz);
            BlockPos p2 = new BlockPos(cx, y + 1, cz);
            if (level.getBlockState(p1).isAir() && level.getBlockState(p2).isAir()) {
                return y + 0.05;
            }
        }
        return SPAWN_Y + 0.05;
    }

    /**
     * Строит атмосферный парящий 15×15 остров Астрального Святилища:
     * - Восьмиугольная платформа из полированного сланца, чёрного камня и аметистовой звезды в полу
     * - Мягкая встроенная подсветка через фиолетовое стекло + 4 угловых аметистовых пилона с фонарями душ
     * - Объёмный парящий скалистый низ с кристаллами аметиста!
     */
    private static void generateAstralIsland(ServerLevel level, int cx, int cz) {
        // 1. Основная парящая платформа (радиус 7 -> 15×15, скошенные углы!)
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                int adx = Math.abs(dx), adz = Math.abs(dz);
                if (adx + adz > 10) continue; // Изящный восьмиугольный контур острова!

                BlockPos top = new BlockPos(cx + dx, ISLAND_Y, cz + dz);
                boolean isBorder = (adx == 7 || adz == 7 || adx + adz == 10);
                boolean isStarAxis = (dx == 0 || dz == 0) && (adx <= 5 && adz <= 5);
                boolean isCenter = (dx == 0 && dz == 0);
                boolean isLanternSpot = (adx == 4 && dz == 0) || (adz == 4 && dx == 0);

                if (isCenter) {
                    level.setBlock(top, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), 3);
                    level.setBlock(top.below(), Blocks.SEA_LANTERN.defaultBlockState(), 3);
                } else if (isLanternSpot) {
                    level.setBlock(top, Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), 3);
                    level.setBlock(top.below(), Blocks.SEA_LANTERN.defaultBlockState(), 3);
                } else if (isBorder) {
                    level.setBlock(top, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 3);
                } else if (isStarAxis) {
                    level.setBlock(top, (adx + adz) % 2 == 0
                            ? Blocks.AMETHYST_BLOCK.defaultBlockState()
                            : Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 3);
                } else if (adx == 2 && adz == 2) {
                    level.setBlock(top, Blocks.AMETHYST_BLOCK.defaultBlockState(), 3);
                } else {
                    level.setBlock(top, Blocks.DEEPSLATE_TILES.defaultBlockState(), 3);
                }

                // 2. Объёмный сужающийся низ парящего острова (Y = 62..59)
                int depth = Math.max(0, 4 - (adx + adz) / 3);
                for (int dy = 1; dy <= depth; dy++) {
                    BlockPos under = new BlockPos(cx + dx, ISLAND_Y - dy, cz + dz);
                    if (isLanternSpot && dy == 1) continue;
                    if (isCenter && dy == 1) continue;
                    if (dy == depth && (adx + adz) % 3 == 0) {
                        level.setBlock(under, Blocks.CRYING_OBSIDIAN.defaultBlockState(), 3);
                    } else if (dy == 1) {
                        level.setBlock(under, Blocks.COBBLED_DEEPSLATE.defaultBlockState(), 3);
                    } else {
                        level.setBlock(under, Blocks.DEEPSLATE.defaultBlockState(), 3);
                    }
                }
            }
        }

        // 3. Четыре изящных угловых пилона-кристалла с Фонарями Душ!
        int[][] corners = {{5, 5}, {5, -5}, {-5, 5}, {-5, -5}};
        for (int[] c : corners) {
            int px = cx + c[0];
            int pz = cz + c[1];
            level.setBlock(new BlockPos(px, ISLAND_Y, pz), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), 3);
            level.setBlock(new BlockPos(px, ISLAND_Y + 1, pz), Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState(), 3);
            level.setBlock(new BlockPos(px, ISLAND_Y + 2, pz), Blocks.AMETHYST_BLOCK.defaultBlockState(), 3);
            level.setBlock(new BlockPos(px, ISLAND_Y + 3, pz), Blocks.SOUL_LANTERN.defaultBlockState(), 3);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl) || !isInAstralPlane(sl)) return;
        if (event.getEntity() instanceof ServerPlayer sp) {
            AstralSanctuaryData.PlayerSanctuary ps = AstralSanctuaryData.get(sl.getServer()).getOrCreate(sp.getUUID());
            if (!isInsidePocket(event.getPos(), ps.centerX(), ps.centerZ())) {
                event.setCanceled(true);
                sp.displayClientMessage(Component.literal("✦ Граница Астрального Плана (21×21, Y 56..84) — дальше пустота!")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel sl) || !isInAstralPlane(sl)) return;
        if (event.getPlayer() instanceof ServerPlayer sp) {
            AstralSanctuaryData.PlayerSanctuary ps = AstralSanctuaryData.get(sl.getServer()).getOrCreate(sp.getUUID());
            if (!isInsidePocket(event.getPos(), ps.centerX(), ps.centerZ())) {
                event.setCanceled(true);
                sp.displayClientMessage(Component.literal("✦ Нельзя разрушать блоки за границей вашего Астрального Плана!")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (isInAstralPlane(event.getEntity().level())) {
            event.setDamageMultiplier(0.0f);
            event.setDistance(0.0f);
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel astralLevel = event.getServer().getLevel(ASTRAL_PLANE_KEY);
        if (astralLevel == null) return;
        var players = astralLevel.players();
        if (players.isEmpty()) return;

        AstralSanctuaryData data = AstralSanctuaryData.get(event.getServer());

        for (ServerPlayer sp : players) {
            if (!sp.isAlive()) continue;
            AstralSanctuaryData.PlayerSanctuary ps = data.getOrCreate(sp.getUUID());
            double cx = ps.centerX() + 0.5;
            double cz = ps.centerZ() + 0.5;
            double dx = sp.getX() - cx;
            double dz = sp.getZ() - cz;

            // 1. Защита от падения в пустоту ниже острова -> мягкий возврат на центр святилища!
            if (sp.getY() < MIN_BUILD_Y - 2.0) {
                double sy = findSafeSpawnY(astralLevel, ps.centerX(), ps.centerZ());
                sp.teleportTo(astralLevel, cx, sy + 0.1, cz, sp.getYRot(), sp.getXRot());
                sp.setDeltaMovement(Vec3.ZERO);
                sp.fallDistance = 0.0f;
                sp.hurtMarked = true;
                astralLevel.playSound(null, cx, sy + 1.0, cz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85f, 1.40f);
                sp.displayClientMessage(Component.literal("✦ Астральный ветер вернул вас обратно на остров!")
                        .withStyle(ChatFormatting.AQUA), true);
                continue;
            }

            // 2. Мягкое удержание в пределах компактного 21×21×28 святилища!
            double limit = BUILD_HALF_SIZE + 0.75;
            boolean outX = Math.abs(dx) > limit;
            boolean outZ = Math.abs(dz) > limit;
            boolean outY = sp.getY() > MAX_BUILD_Y + 1.2;
            if (outX || outZ || outY) {
                double nx = outX ? cx + Math.copySign(limit - 0.35, dx) : sp.getX();
                double nz = outZ ? cz + Math.copySign(limit - 0.35, dz) : sp.getZ();
                double ny = outY ? (MAX_BUILD_Y + 0.6) : sp.getY();
                sp.teleportTo(astralLevel, nx, ny, nz, sp.getYRot(), sp.getXRot());
                sp.setDeltaMovement(outX ? -Math.signum(dx) * 0.20 : sp.getDeltaMovement().x,
                        outY ? -0.15 : sp.getDeltaMovement().y,
                        outZ ? -Math.signum(dz) * 0.20 : sp.getDeltaMovement().z);
                sp.hurtMarked = true;
                if (sp.tickCount % 20 == 0) {
                    sp.displayClientMessage(Component.literal("✦ Вы достигли края своего Астрального Плана (21×21).")
                            .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
            }

            // 3. Мирный статус святилища: убираем случайных враждебных мобов рядом с игроком
            if (sp.tickCount % 30 == 0) {
                for (var mob : astralLevel.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(24.0),
                        m -> m instanceof Enemy)) {
                    mob.discard();
                }
            }
        }
    }
}
