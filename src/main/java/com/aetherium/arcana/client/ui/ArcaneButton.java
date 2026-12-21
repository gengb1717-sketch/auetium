package com.aetherium.arcana.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Кастомная анимированная кнопка в стиле Aetherium Arcana:
 * плавная подсветка при наведении, градиентная обсидиановая подложка,
 * цветная полоса статуса слева, бегущий блик и аккуратная типографика.
 */
public class ArcaneButton extends Button {

    public enum Style {
        PRIMARY_GOLD,
        PRIMARY_ICE,
        PRIMARY_SLIME,
        PRIMARY_GRAVITY,
        PRIMARY_ASH,
        PRIMARY_CLOUD,
        PRIMARY_CLOUD_AWAKENED,
        PRIMARY_ICE_AWAKENED,
        PRIMARY_FIRE_AWAKENED,
        PRIMARY_GRAVITY_AWAKENED,
        PRIMARY_EARTH,
        PRIMARY_VOID,
        PRIMARY_STARS,
        PRIMARY_RUNES,
        PRIMARY_TIME,
        PRIMARY_GOLEM,
        PRIMARY_LIGHTNING,
        PRIMARY_ILLUSION,
        PRIMARY_DEATH,
        SPELL_UNLOCKED,
        SPELL_AVAILABLE,
        SPELL_LOCKED,
        DANGER
    }

    private Style style = Style.PRIMARY_GOLD;
    private String rightTag = "";
    private float hoverAnim = 0.0f;
    private long lastRenderMs = System.currentTimeMillis();

    public ArcaneButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }

    public ArcaneButton setStyle(Style style) {
        this.style = style;
        return this;
    }

    public ArcaneButton setRightTag(String tag) {
        this.rightTag = tag != null ? tag : "";
        return this;
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.05f, (now - lastRenderMs) / 1000.0f);
        lastRenderMs = now;

        float target = (this.isHoveredOrFocused() && this.active) ? 1.0f : (this.isHoveredOrFocused() ? 0.45f : 0.0f);
        hoverAnim += (target - hoverAnim) * Math.min(1.0f, dt * 14.0f);

        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        float timeSec = (now % 60000L) / 1000.0f;

        int bgTop, bgBot, borderCol, accentCol, textCol;
        switch (style) {
            case PRIMARY_FIRE_AWAKENED -> {
                bgTop = 0xEE4A1208; bgBot = 0xEE220604;
                borderCol = active ? 0xFFFF7B29 : 0xFF7D3418;
                accentCol = 0xFFFFE47A;
                textCol = active ? 0xFFFFF4D6 : 0xFFA68674;
            }
            case PRIMARY_GRAVITY_AWAKENED -> {
                bgTop = 0xEE1C0A38; bgBot = 0xEE080214;
                borderCol = active ? 0xFFD08CFF : 0xFF5D2D8A;
                accentCol = 0xFFFFE680;
                textCol = active ? 0xFFF8EBFF : 0xFF9A7CB8;
            }
            case PRIMARY_ICE_AWAKENED -> {
                bgTop = 0xEE082442; bgBot = 0xEE041126;
                borderCol = active ? 0xFF8CF6FF : 0xFF286882;
                accentCol = 0xFFE6FCFF;
                textCol = active ? 0xFFF0FEFF : 0xFF7FA6B8;
            }
            case PRIMARY_ICE -> {
                bgTop = 0xEE102A42; bgBot = 0xEE0A1829;
                borderCol = active ? 0xFF5CE1FF : 0xFF284860;
                accentCol = 0xFF80F0FF;
                textCol = active ? 0xFFE6FAFF : 0xFF6A8599;
            }
            case PRIMARY_SLIME -> {
                bgTop = 0xEE0D2E1B; bgBot = 0xEE071A10;
                borderCol = active ? 0xFF39E66B : 0xFF235935;
                accentCol = 0xFF7BFF98;
                textCol = active ? 0xFFE3FFEB : 0xFF6A9478;
            }
            case PRIMARY_GRAVITY -> {
                bgTop = 0xEE22103D; bgBot = 0xEE110722;
                borderCol = active ? 0xFFB96BFF : 0xFF4C2B73;
                accentCol = 0xFFFFE09E;
                textCol = active ? 0xFFF5E6FF : 0xFF8C73A8;
            }
            case PRIMARY_ASH -> {
                bgTop = 0xEE291C1B; bgBot = 0xEE161010;
                borderCol = active ? 0xFFE07A48 : 0xFF593D35;
                accentCol = 0xFFFFC9A8;
                textCol = active ? 0xFFFFE8DC : 0xFF917A74;
            }
            case PRIMARY_CLOUD_AWAKENED -> {
                bgTop = 0xEE382908; bgBot = 0xEE141E3D;
                borderCol = active ? 0xFFFFE678 : 0xFF7D6928;
                accentCol = 0xFF78E2FF;
                textCol = active ? 0xFFFFF8D6 : 0xFFA6A082;
            }
            case PRIMARY_CLOUD -> {
                bgTop = 0xEE1B2C47; bgBot = 0xEE101A2E;
                borderCol = active ? 0xFFBCE4FF : 0xFF446388;
                accentCol = 0xFFFFF0A8;
                textCol = active ? 0xFFF2FAFF : 0xFF8DA6C4;
            }
            case PRIMARY_EARTH -> {
                bgTop = 0xEE2B2114; bgBot = 0xEE17110A;
                borderCol = active ? 0xFFD49A42 : 0xFF5C472A;
                accentCol = 0xFFFFD466;
                textCol = active ? 0xFFFFF0D4 : 0xFF99866A;
            }
            case PRIMARY_VOID -> {
                bgTop = 0xEE140414; bgBot = 0xEE08020A;
                borderCol = active ? 0xFFFF2E88 : 0xFF5C1A3B;
                accentCol = 0xFF54F5FF;
                textCol = active ? 0xFFFFE6F2 : 0xFF996B84;
            }
            case PRIMARY_STARS -> {
                bgTop = 0xEE0D1A3D; bgBot = 0xEE070E24;
                borderCol = active ? 0xFFFFD866 : 0xFF3A4D82;
                accentCol = 0xFF66C7FF;
                textCol = active ? 0xFFFFF6D6 : 0xFF8C9EC4;
            }
            case PRIMARY_RUNES -> {
                bgTop = 0xEE0A2620; bgBot = 0xEE051412;
                borderCol = active ? 0xFF38F5B0 : 0xFF1E5C48;
                accentCol = 0xFFFFE066;
                textCol = active ? 0xFFE3FFF4 : 0xFF6B998B;
            }
            case PRIMARY_TIME -> {
                bgTop = 0xEE2B2212; bgBot = 0xEE0F1B24;
                borderCol = active ? 0xFFE8C872 : 0xFF6B5830;
                accentCol = 0xFF5CE6DC;
                textCol = active ? 0xFFFFF5D6 : 0xFFA39476;
            }
            case PRIMARY_DEATH -> {
                bgTop = 0xEE11141C; bgBot = 0xEE06080C;
                borderCol = active ? 0xFFC8D8EC : 0xFF475266;
                accentCol = 0xFFEAF2FF;
                textCol = active ? 0xFFF0F6FF : 0xFF828FA6;
            }
            case PRIMARY_ILLUSION -> {
                bgTop = 0xEE2B0E47; bgBot = 0xEE140729;
                borderCol = active ? 0xFFEA6BFF : 0xFF6B368A;
                accentCol = 0xFF6CF7FF;
                textCol = active ? 0xFFFCEBFF : 0xFFA284BA;
            }
            case PRIMARY_LIGHTNING -> {
                bgTop = 0xEE0B1A3B; bgBot = 0xEE060D24;
                borderCol = active ? 0xFF38D4FF : 0xFF285880;
                accentCol = 0xFFD2B4FF;
                textCol = active ? 0xFFE6FAFF : 0xFF7094B8;
            }
            case PRIMARY_GOLEM -> {
                bgTop = 0xEE2B1C10; bgBot = 0xEE170F08;
                borderCol = active ? 0xFFE89B4C : 0xFF634326;
                accentCol = 0xFF4CE8FF;
                textCol = active ? 0xFFFFEED9 : 0xFF9E846C;
            }
            case SPELL_UNLOCKED -> {
                bgTop = 0xEE132C24; bgBot = 0xEE0A1A16;
                borderCol = 0xFF42C98E;
                accentCol = 0xFF66F2B0;
                textCol = 0xFFADFAD6;
            }
            case SPELL_AVAILABLE -> {
                bgTop = 0xEE241736; bgBot = 0xEE140C21;
                borderCol = active ? 0xFFF0B446 : 0xFF6E518A;
                accentCol = active ? 0xFFFFD86B : 0xFF9C7DC2;
                textCol = active ? 0xFFFFF4D6 : 0xFFB0A3C7;
            }
            case SPELL_LOCKED -> {
                bgTop = 0xDD140E1A; bgBot = 0xDD0D0912;
                borderCol = 0xFF453654;
                accentCol = 0xFF7D546B;
                textCol = 0xFF807291;
            }
            case DANGER -> {
                bgTop = 0xEE36121A; bgBot = 0xEE1E090E;
                borderCol = active ? 0xFFFF5E6E : 0xFF5C2B33;
                accentCol = 0xFFFF7A85;
                textCol = active ? 0xFFFFD6DA : 0xFF8C5D64;
            }
            default -> { // PRIMARY_GOLD
                bgTop = 0xEE2B1B12; bgBot = 0xEE190E0A;
                borderCol = active ? 0xFFE8A438 : 0xFF594430;
                accentCol = 0xFFFFD466;
                textCol = active ? 0xFFFFF0CC : 0xFF8C7B6B;
            }
        }

        // Подсветка фона при наведении
        int hiTop = ArcaneUiUtils.lerpColor(bgTop, (0xEE000000 | (accentCol & 0xFFFFFF)), hoverAnim * 0.24f);
        int hiBorder = ArcaneUiUtils.lerpColor(borderCol, 0xFFFFFFFF, hoverAnim * 0.45f);

        // Тонкое внешнее свечение при наведении
        if (hoverAnim > 0.05f && active) {
            int ga = (int) (hoverAnim * 70.0f);
            gg.fill(x - 1, y - 1, x + w + 1, y + h + 1, (ga << 24) | (accentCol & 0xFFFFFF));
        }

        gg.fillGradient(x, y, x + w, y + h, hiTop, bgBot);
        gg.renderOutline(x, y, w, h, hiBorder);

        // Акцентная полоска слева
        gg.fill(x + 1, y + 1, x + 3, y + h - 1, accentCol);

        // Верхний глянцевый блик
        int sheenA = (int) (18 + hoverAnim * 36);
        gg.fill(x + 3, y + 1, x + w - 1, y + 3, (sheenA << 24) | 0xFFFFFF);

        // Лёгкий бегущий блик на активных кнопках при наведении
        if (active && hoverAnim > 0.25f) {
            float sweep = (timeSec * 1.15f) % 1.0f;
            int sx = x + 3 + (int) ((w - 22) * sweep);
            int sa = (int) (hoverAnim * 48.0f);
            gg.fill(sx, y + 1, Math.min(x + w - 1, sx + 18), y + h - 1, (sa << 24) | 0xFFFFFF);
        }

        Font font = Minecraft.getInstance().font;
        int textY = y + (h - 8) / 2;

        if (!rightTag.isEmpty()) {
            int tagW = font.width(rightTag);
            int tagX = x + w - tagW - 5;
            gg.drawString(font, rightTag, tagX, textY, accentCol, false);

            String label = getMessage().getString();
            int maxLabelW = (tagX - (x + 6)) - 3;
            String clipped = font.plainSubstrByWidth(label, Math.max(20, maxLabelW));
            if (clipped.length() < label.length() && clipped.length() > 1) {
                clipped = clipped.substring(0, clipped.length() - 1) + "…";
            }
            gg.drawString(font, clipped, x + 6, textY, textCol, true);
        } else {
            gg.drawCenteredString(font, getMessage(), x + w / 2 + 1, textY, textCol);
        }
    }
}
