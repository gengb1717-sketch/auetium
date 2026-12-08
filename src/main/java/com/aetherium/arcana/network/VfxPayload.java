package com.aetherium.arcana.network;

import com.aetherium.arcana.AetheriumMod;
import com.aetherium.arcana.client.ClientVfxHooks;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record VfxPayload(
        int vfxType,
        double x, double y, double z,
        double dx, double dy, double dz,
        float scale
) implements CustomPacketPayload {

    // Fire & General VFX
    public static final int TYPE_CAST_SIGIL = 0;
    public static final int TYPE_SOLAR_LANCE = 1;
    public static final int TYPE_SOLAR_IMPACT = 2;
    public static final int TYPE_INFERNO_VORTEX = 3;
    public static final int TYPE_ALTAR_RITUAL = 4;
    public static final int TYPE_PHOENIX_FAN = 5;
    public static final int TYPE_SUPERNOVA_RING = 6;
    public static final int TYPE_BLAZING_DASH = 7;
    public static final int TYPE_FIRE_PILLAR = 8;
    public static final int TYPE_METEOR_CALL = 9;
    public static final int TYPE_METEOR_IMPACT = 10;
    public static final int TYPE_SOLAR_CROWN_AURA = 11;
    public static final int TYPE_SOLAR_BEAM = 12;

    // Ice School VFX
    public static final int TYPE_CAST_SIGIL_ICE = 13;
    public static final int TYPE_ALTAR_RITUAL_ICE = 14;
    public static final int TYPE_FROST_SHATTER = 15;
    public static final int TYPE_ICE_BEAM_TETHER = 16;
    public static final int TYPE_FROST_BEACON = 17;
    public static final int TYPE_GLACIAL_BASTION = 18;
    public static final int TYPE_STALACTITE_PORTAL = 19;
    public static final int TYPE_STALACTITE_DROP = 20;
    public static final int TYPE_CRYO_ANCHOR = 21;
    public static final int TYPE_SHATTER_WAVE = 22;
    public static final int TYPE_GLACIAL_RIFT = 23;
    public static final int TYPE_WINTERS_DOMAIN = 24;
    public static final int TYPE_ICE_SPEAR_DART = 25;

    // Slime School VFX (Epic)
    public static final int TYPE_CAST_SIGIL_SLIME = 26;
    public static final int TYPE_ALTAR_RITUAL_SLIME = 27;
    public static final int TYPE_SLIME_SPLASH = 28;       // Взрыв и брызги слизи
    public static final int TYPE_SLIME_GLOB_STEP = 29;    // Летящий/прыгающий сгусток слизи (A->B)
    public static final int TYPE_SLIME_GLIDE_TRAIL = 30;  // Скользкая лента слизи за игроком
    public static final int TYPE_SLIME_SIPHON_BEAM = 31;  // Поток высасывания жизни (враг -> маг)
    public static final int TYPE_SLIME_MIRE = 32;         // Пузырящееся клейкое болото
    public static final int TYPE_SLIME_TRAMPOLINE = 33;   // Упругий 3D батут слизи
    public static final int TYPE_VISCOUS_EMBRACE = 34;    // Кокон слизи вокруг мага с приклеенными врагами
    public static final int TYPE_GELATINOUS_TITAN = 35;   // Гигантский купол живой слизи (ультимейт)

    public static final Type<VfxPayload> TYPE = new Type<>(AetheriumMod.id("vfx_spawn"));

    public static final StreamCodec<ByteBuf, VfxPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public VfxPayload decode(ByteBuf buf) {
            int type = ByteBufCodecs.VAR_INT.decode(buf);
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            double dx = buf.readDouble();
            double dy = buf.readDouble();
            double dz = buf.readDouble();
            float scale = buf.readFloat();
            return new VfxPayload(type, x, y, z, dx, dy, dz, scale);
        }

        @Override
        public void encode(ByteBuf buf, VfxPayload val) {
            ByteBufCodecs.VAR_INT.encode(buf, val.vfxType);
            buf.writeDouble(val.x);
            buf.writeDouble(val.y);
            buf.writeDouble(val.z);
            buf.writeDouble(val.dx);
            buf.writeDouble(val.dy);
            buf.writeDouble(val.dz);
            buf.writeFloat(val.scale);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(VfxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientVfxHooks.handlePacket(payload));
    }
}
