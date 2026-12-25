package com.jurassicpay;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.math.BigDecimal;
import java.util.List;

/**
 * Heavily themed Raptor Squad Park Profit HUD (full paddock card + compact bar mode),
 * with bolted rivets, amber fossil badge, darkened sparkline w/ T-Rex & Triceratops tip,
 * and integrated animated creature strip (Blue raptor, Echo Pterodactyl, Delta bush dino, Charlie Mosasaurus).
 */
public final class JurassicHud {
    public static final int PROFIT_W = 216, PROFIT_H = 88;
    public static final int COMPACT_W = 196, COMPACT_H = 18;
    public static final int STREAK_W = 216, STREAK_H = 36;
    public static final int TAX_W    = 160, TAX_H    = 34;
    public static final int GIVEAWAY_W = 204, GIVEAWAY_H = 122;

    // Hunt Streak +1 gain animation state
    private static final long STREAK_GAIN_MS = 900L;
    private static int lastSeenStreak = -1;
    private static long streakGainAtMs = 0L;
    private static boolean streakGainWasBest = false;

    public static void triggerStreakGain(boolean newBest) {
        streakGainAtMs = System.currentTimeMillis();
        streakGainWasBest = newBest;
    }

    private JurassicHud() {}

    public static void renderAll(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        JurassicPayConfig cfg = JurassicPayConfig.get();
        ProfitTracker pt = ProfitTracker.get();
        float scale = cfg.getHudScale();

        if (cfg.showProfitHud) {
            if (cfg.compactProfitHud) {
                drawCompactProfitBar(g, mc, cfg.profitHudX, cfg.profitHudY, pt, cfg.taxPercent, scale);
            } else {
                drawProfitCard(g, mc, cfg.profitHudX, cfg.profitHudY, pt, scale);
            }
        }
        if (cfg.showStreakHud) {
            drawStreakCard(g, mc, cfg.streakHudX, cfg.streakHudY, pt, scale);
        }
        if (cfg.showTaxHud) {
            drawTaxCard(g, mc, cfg.taxHudX, cfg.taxHudY, pt, cfg.taxPercent, scale);
        }
        if (cfg.showGiveawayHud) {
            drawGiveawayCard(g, mc, cfg.giveawayHudX, cfg.giveawayHudY, scale);
        }

        // Toast notifications (bottom-right)
        List<Notices.NoteView> notes = Notices.active();
        if (!notes.isEmpty()) {
            int sw = mc.getWindow().getGuiScaledWidth();
            int sh = mc.getWindow().getGuiScaledHeight();
            int ny = sh - 28;
            Theme.SquadTheme th = Theme.active();
            for (Notices.NoteView n : notes) {
                int tw = mc.font.width(n.text()) + 16;
                int nx = sw - tw - 10;
                g.fill(nx, ny, nx + tw, ny + 18, Theme.withAlpha(th.bg, n.alpha() * 0.92f));
                g.fill(nx, ny, nx + 3, ny + 18, Theme.withAlpha(n.accentColor(), n.alpha()));
                g.drawString(mc.font, n.text(), nx + 8, ny + 5, Theme.withAlpha(Theme.CREAM_TEXT, n.alpha()), false);
                ny -= 22;
            }
        }
    }

    public static void drawProfitCard(GuiGraphics g, Minecraft mc, int x, int y, ProfitTracker pt, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);

        Theme.SquadTheme th = Theme.active();
        BigDecimal net = pt.getNetProfit();
        boolean isDown = net.signum() < 0;
        int accent = isDown ? Theme.INGEN_RED : th.accent;
        int valCol = isDown ? Theme.INGEN_RED : th.accentSoft;

        // Drop shadow + base paddock frame
        g.fill(2, 2, PROFIT_W + 2, PROFIT_H + 2, 0x66000000);
        g.fill(0, 0, PROFIT_W, PROFIT_H, th.bg);

        // Subtle corner texture per Raptor Squad theme
        drawCornerTexture(g, th, isDown);

        // Outer border + thick left electric bar
        g.fill(0, 0, PROFIT_W, 1, accent);
        g.fill(0, PROFIT_H - 1, PROFIT_W, PROFIT_H, accent);
        g.fill(0, 0, 1, PROFIT_H, accent);
        g.fill(PROFIT_W - 1, 0, PROFIT_W, PROFIT_H, accent);
        g.fill(0, 3, 4, PROFIT_H - 3, accent);

        // Bolted corner rivets
        int rivet = Theme.mix(th.bg, accent, 0.72f);
        g.fill(6, 4, 8, 6, rivet);
        g.fill(PROFIT_W - 6, 4, PROFIT_W - 4, 6, rivet);
        g.fill(6, PROFIT_H - 6, 8, PROFIT_H - 4, rivet);
        g.fill(PROFIT_W - 6, PROFIT_H - 6, PROFIT_W - 4, PROFIT_H - 4, rivet);

        // Amber fossil mosquito-gem badge
        g.fill(9, 6, 19, 16, Theme.mix(th.bg, accent, 0.22f));
        g.fill(12, 8, 16, 14, Theme.AMBER_GOLD);
        g.fill(13, 10, 15, 12, 0xFF78350F);

        g.drawString(mc.font, th.id + "  •  PARK PROFIT", 23, 7, th.accent, false);

        // LIVE / DOWN pill
        String liveTxt = !pt.tracking ? "PAUSED" : (isDown ? "DOWN" : "LIVE");
        int liveCol = !pt.tracking ? Theme.AMBER_GOLD : (isDown ? Theme.INGEN_RED : Theme.JUNGLE_GREEN);
        int pw = mc.font.width(liveTxt) + 12;
        int px = PROFIT_W - pw - 8;
        g.fill(px, 6, px + pw, 16, Theme.mix(th.bg, liveCol, 0.16f));
        g.fill(px + 3, 10, px + 5, 12, liveCol);
        g.drawString(mc.font, liveTxt, px + 8, 7, liveCol, false);

        // Big net profit figure
        g.drawString(mc.font, Money.formatSigned(net), 9, 22, valCol, true);
        g.drawString(mc.font, isDown ? "▼ Fence Alert" : "▲ Paddock Active", 9, 34, Theme.mix(th.bg, Theme.CREAM_TEXT, 0.65f), false);

        // Darkened theme-tinted sparkline w/ tiny dino tip
        drawMiniSparkline(g, PROFIT_W - 88, 20, 80, 29, th, accent, isDown);

        // Divider + 4-stat compact row (auto-spaced so nothing clips past right border)
        g.fill(8, 52, PROFIT_W - 8, 53, Theme.mix(th.bg, accent, 0.35f));
        String sIn  = "IN " + Money.format(pt.getReceived());
        String sOut = "OUT " + Money.format(pt.getSent());
        String sS   = "S " + Money.format(pt.getSellTotal());
        String sB   = "B " + Money.format(pt.getBuyTotal());
        int totalStatW = mc.font.width(sIn) + mc.font.width(sOut) + mc.font.width(sS) + mc.font.width(sB);
        int availW = PROFIT_W - 18;
        int statGap = Math.max(3, (availW - totalStatW) / 3);
        int sx = 9;
        g.drawString(mc.font, sIn,  sx, 56, Theme.JUNGLE_GREEN, false); sx += mc.font.width(sIn) + statGap;
        g.drawString(mc.font, sOut, sx, 56, Theme.INGEN_RED, false);    sx += mc.font.width(sOut) + statGap;
        g.drawString(mc.font, sS,   sx, 56, Theme.AMBER_GOLD, false);   sx += mc.font.width(sS) + statGap;
        g.drawString(mc.font, sB,   Math.min(sx, PROFIT_W - 8 - mc.font.width(sB)), 56, th.accentSoft, false);

        // Integrated animated bottom creature strip (18px tall)
        int stripY = PROFIT_H - 19;
        g.fill(4, stripY, PROFIT_W - 1, PROFIT_H - 1, th.stripBg);
        g.fill(4, stripY, PROFIT_W - 1, stripY + 1, Theme.mix(th.bg, accent, 0.42f));
        drawThemeCreatureStrip(g, 4, stripY + 1, PROFIT_W - 5, 17, th, false);

        g.pose().popMatrix();
    }

    public static void drawCompactProfitBar(GuiGraphics g, Minecraft mc, int x, int y, ProfitTracker pt, double taxPct, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);

        Theme.SquadTheme th = Theme.active();
        BigDecimal net = pt.getNetProfit();
        boolean isDown = net.signum() < 0;
        int accent = isDown ? Theme.INGEN_RED : th.accent;
        int gem = isDown ? Theme.INGEN_RED : Theme.JUNGLE_GREEN;

        g.fill(0, 0, COMPACT_W, COMPACT_H, th.bg);
        g.fill(0, 0, COMPACT_W, 1, accent);
        g.fill(0, COMPACT_H - 1, COMPACT_W, COMPACT_H, accent);
        g.fill(0, 0, 1, COMPACT_H, accent);
        g.fill(COMPACT_W - 1, 0, COMPACT_W, COMPACT_H, accent);
        g.fill(5, 6, 10, 11, gem);

        String line = th.id + "  " + Money.formatSigned(net) + " | STR " + pt.streak + "W | TAX " + String.format("%.0f%%", taxPct);
        g.drawString(mc.font, line, 14, 5, isDown ? Theme.INGEN_RED : th.accentSoft, false);

        g.pose().popMatrix();
    }

    public static void drawStreakCard(GuiGraphics g, Minecraft mc, int x, int y, ProfitTracker pt, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);

        Theme.SquadTheme th = Theme.active();
        int cur = pt.streak;
        int best = Math.max(pt.bestStreak, cur);
        boolean isNewBest = cur > 0 && cur >= pt.bestStreak;
        boolean isHot = cur >= 3;
        boolean isApex = cur >= 5;

        long nowMs = System.currentTimeMillis();
        double now = nowMs / 1000.0;
        if (lastSeenStreak == -1) {
            lastSeenStreak = cur;
        } else if (cur > lastSeenStreak) {
            streakGainAtMs = nowMs;
            streakGainWasBest = isNewBest;
            lastSeenStreak = cur;
        } else if (cur < lastSeenStreak) {
            lastSeenStreak = cur;
        }

        long elapsed = nowMs - streakGainAtMs;
        float gp = (streakGainAtMs > 0L && elapsed >= 0L && elapsed < STREAK_GAIN_MS)
                ? (elapsed / (float) STREAK_GAIN_MS)
                : -1f;
        boolean gaining = gp >= 0f;
        float gFade = gaining ? (1f - gp) : 0f;
        float gFlash = gaining ? (gFade * gFade) : 0f;
        int kickY = gaining ? (int) -Math.round(Math.sin(gp * Math.PI) * 2.0) : 0;

        float pulse = 0.5f + 0.5f * (float) Math.sin(now * (isApex ? 6.0 : 3.2));

        int accent = cur == 0
                ? th.border
                : (isNewBest ? Theme.mix(th.accent, Theme.AMBER_GOLD, 0.45f + 0.35f * pulse) : th.accent);
        if (gaining) {
            accent = Theme.mix(accent, streakGainWasBest ? 0xFFFFF3B0 : 0xFFFFFFFF, gFlash * 0.65f);
        }
        int barCol = cur == 0 ? th.muted : (isApex ? Theme.AMBER_GOLD : (isHot ? Theme.mix(th.accent, Theme.AMBER_GOLD, 0.55f) : th.accent));

        if (kickY != 0) {
            g.pose().translate(0, kickY);
        }

        // Expanding shockwave border ring on +1
        if (gaining) {
            int pad = 1 + Math.round(gp * 6f);
            int ringCol = Theme.withAlpha(streakGainWasBest ? Theme.AMBER_GOLD : th.accentSoft, gFade * 0.72f);
            g.fill(-pad, -pad, STREAK_W + pad, -pad + 1, ringCol);
            g.fill(-pad, STREAK_H + pad - 1, STREAK_W + pad, STREAK_H + pad, ringCol);
            g.fill(-pad, -pad, -pad + 1, STREAK_H + pad, ringCol);
            g.fill(STREAK_W + pad - 1, -pad, STREAK_W + pad, STREAK_H + pad, ringCol);
        }

        // Drop shadow + base paddock frame
        g.fill(2, 2, STREAK_W + 2, STREAK_H + 2, 0x66000000);
        g.fill(0, 0, STREAK_W, STREAK_H, th.bg);

        // Quick inner highlight flash on +1
        if (gaining) {
            int flashCol = Theme.withAlpha(streakGainWasBest ? Theme.AMBER_GOLD : 0xFFFFFFFF, gFlash * 0.28f);
            g.fill(1, 1, STREAK_W - 1, STREAK_H - 1, flashCol);
        }

        // Subtle recessed inner highlight + corner ambient tint
        g.fill(4, 1, STREAK_W - 1, 13, Theme.mix(th.bg, accent, cur == 0 ? 0.06f : 0.11f));

        // Per-theme ambient artwork behind text
        drawStreakThemeFx(g, th, now, cur);

        // Outer border + thick left electric bar
        g.fill(0, 0, STREAK_W, 1, accent);
        g.fill(0, STREAK_H - 1, STREAK_W, STREAK_H, accent);
        g.fill(0, 0, 1, STREAK_H, accent);
        g.fill(STREAK_W - 1, 0, STREAK_W, STREAK_H, accent);
        g.fill(0, 2, 3, STREAK_H - 2, barCol);

        // Animated shimmer sweep along top edge when streak is hot (3+)
        if (isHot) {
            int sweepX = 4 + (int) (((now * 70.0) % (STREAK_W + 24)) - 12);
            int sx1 = Math.max(4, sweepX);
            int sx2 = Math.min(STREAK_W - 1, sweepX + 16);
            if (sx2 > sx1) {
                g.fill(sx1, 0, sx2, 1, Theme.withAlpha(0xFFFFFFFF, 0.55f));
            }
        }

        // Bolted corner rivets (matching Profit HUD)
        int rivet = Theme.mix(th.bg, accent, 0.72f);
        g.fill(5, 3, 7, 5, rivet);
        g.fill(STREAK_W - 5, 3, STREAK_W - 3, 5, rivet);
        g.fill(5, STREAK_H - 5, 7, STREAK_H - 3, rivet);
        g.fill(STREAK_W - 5, STREAK_H - 5, STREAK_W - 3, STREAK_H - 3, rivet);

        // Left icon badge (22x22)
        int bx = 9, by = 7, bs = 22;
        g.fill(bx, by, bx + bs, by + bs, th.sparkBg);
        g.fill(bx, by, bx + bs, by + 1, Theme.mix(th.sparkBg, barCol, 0.7f));
        g.fill(bx, by + bs - 1, bx + bs, by + bs, Theme.mix(th.sparkBg, barCol, 0.7f));
        g.fill(bx, by, bx + 1, by + bs, Theme.mix(th.sparkBg, barCol, 0.7f));
        g.fill(bx + bs - 1, by, bx + bs, by + bs, Theme.mix(th.sparkBg, barCol, 0.7f));
        drawStreakBadgeIcon(g, bx, by, cur, barCol, th, now);

        // Content origin
        int cx = 37;

        // Top row: label + tier pill
        g.drawString(mc.font, "HUNT STREAK", cx, 5, cur == 0 ? th.muted : th.accent, false);

        String bestTxt = isNewBest ? "NEW BEST" : ("BEST " + best);
        int bestCol = isNewBest ? Theme.AMBER_GOLD : th.muted;
        int bpw = mc.font.width(bestTxt) + 8;
        int bpx = STREAK_W - bpw - 8;
        g.fill(bpx, 4, bpx + bpw, 13, Theme.mix(th.bg, bestCol, isNewBest ? 0.22f : 0.12f));
        g.fill(bpx, 4, bpx + bpw, 5, Theme.withAlpha(bestCol, isNewBest ? 0.75f : 0.35f));
        g.drawString(mc.font, bestTxt, bpx + 4, 5, bestCol, false);

        // Middle row: bold hero streak number + unit + status tag
        String numStr = String.valueOf(cur);
        int numY = 15 - (gaining && gp < 0.35f ? (int) Math.round(Math.sin((gp / 0.35f) * Math.PI) * 2.0) : 0);
        int numCol = cur == 0 ? th.muted : (isNewBest ? Theme.AMBER_GOLD : th.accentSoft);
        if (gaining && gp < 0.45f) {
            numCol = Theme.mix(numCol, 0xFFFFFFFF, (1f - gp / 0.45f) * 0.85f);
        }
        g.drawString(mc.font, ParkFont.bold(numStr), cx, numY, numCol, true);
        int nw = ParkFont.width(mc.font, numStr);
        g.drawString(mc.font, cur == 1 ? "WIN" : "WINS", cx + nw + 4, 16, Theme.mix(th.bg, Theme.CREAM_TEXT, 0.72f), false);

        String tier = cur >= 5 ? "APEX" : (cur >= 3 ? "HOT" : (cur >= 1 ? "LIVE" : "COLD"));
        int tierCol = cur >= 5 ? Theme.AMBER_GOLD : (cur >= 3 ? 0xFFFB923C : (cur >= 1 ? Theme.JUNGLE_GREEN : th.muted));
        int tpw = mc.font.width(tier) + 8;
        int tpx = STREAK_W - tpw - 8;
        g.fill(tpx, 15, tpx + tpw, 24, Theme.mix(th.bg, tierCol, 0.18f));
        g.drawString(mc.font, tier, tpx + 4, 16, tierCol, false);

        // Bottom progress bar toward best streak
        int barX = cx;
        int barY = 28;
        int barW = STREAK_W - barX - 8;
        int barH = 3;
        g.fill(barX, barY, barX + barW, barY + barH, th.sparkBg);
        float frac = best <= 0 ? 0f : Math.min(1f, cur / (float) best);
        int fillW = Math.round(barW * frac);
        if (fillW > 0) {
            int fillCol = isNewBest ? Theme.mix(Theme.AMBER_GOLD, 0xFFFFE082, 0.35f * pulse) : barCol;
            g.fill(barX, barY, barX + fillW, barY + barH, fillCol);
            // Bright leading tip pixel
            g.fill(barX + fillW - 1, barY, barX + fillW, barY + barH, 0xFFFFFFFF);
        }

        // Burst sparks from icon badge + floating "+1" pop-up on streak gain
        if (gaining) {
            int sparkCol = streakGainWasBest ? Theme.AMBER_GOLD : th.accentSoft;
            int ocx = bx + bs / 2;
            int ocy = by + bs / 2;
            double[] angles = {0.2, 1.15, 2.25, 3.35, 4.45, 5.45};
            for (int i = 0; i < angles.length; i++) {
                double dist = 8.0 + gp * (14.0 + (i % 2) * 5.0);
                int sx = ocx + (int) Math.round(Math.cos(angles[i]) * dist);
                int sy = ocy + (int) Math.round(Math.sin(angles[i]) * dist);
                int sc = Theme.withAlpha(i % 2 == 0 ? 0xFFFFFFFF : sparkCol, gFade * 0.9f);
                g.fill(sx, sy, sx + 2, sy + 2, sc);
            }

            // Fast shimmer bar racing across top edge
            int raceX = 3 + Math.round(gp * (STREAK_W + 18)) - 14;
            int rx1 = Math.max(3, raceX);
            int rx2 = Math.min(STREAK_W - 1, raceX + 20);
            if (rx2 > rx1) {
                g.fill(rx1, 0, rx2, 2, Theme.withAlpha(0xFFFFFFFF, gFade * 0.85f));
            }

            // Floating "+1" / "+1 BEST!" pop-up rising above card
            String popTxt = streakGainWasBest ? "+1 BEST!" : "+1";
            int popX = STREAK_W - ParkFont.width(mc.font, popTxt) - 8;
            int popY = -5 - Math.round(gp * 11f);
            int popCol = Theme.withAlpha(streakGainWasBest ? Theme.AMBER_GOLD : 0xFFFFFFFF, Math.min(1f, gFade * 1.45f));
            g.drawString(mc.font, ParkFont.bold(popTxt), popX, popY, popCol, true);
        }

        g.pose().popMatrix();
    }

    private static void drawStreakThemeFx(GuiGraphics g, Theme.SquadTheme th, double now, int streak) {
        switch (th) {
            case BLUE -> {
                // Velo: faint diagonal claw marks + drifting meteor embers
                int claw = Theme.withAlpha(th.accent, 0.12f);
                for (int i = 0; i < 3; i++) {
                    int sx = STREAK_W - 62 + i * 9;
                    g.fill(sx + 4, 3, sx + 6, 12, claw);
                    g.fill(sx + 2, 12, sx + 4, 22, claw);
                    g.fill(sx, 22, sx + 2, 30, claw);
                }
                int emberCount = streak >= 5 ? 5 : 3;
                for (int i = 0; i < emberCount; i++) {
                    float t = (float) ((now * (0.35 + i * 0.08) + i * 0.27) % 1.0);
                    int ex = 44 + ((i * 39) % (STREAK_W - 60)) + (int) Math.round(t * 10.0);
                    int ey = STREAK_H - 4 - (int) Math.round(t * (STREAK_H - 8));
                    int ec = i % 2 == 0 ? Theme.AMBER_GOLD : th.accentSoft;
                    g.fill(ex, ey, ex + 2, ey + 2, Theme.withAlpha(ec, (1f - t) * 0.55f));
                }
            }
            case ECHO -> {
                // Star: twinkling starfield + mini shooting star
                int[][] stars = {{46, 7}, {68, 22}, {92, 9}, {118, 19}, {140, 8}, {162, 23}, {188, 11}, {204, 22}};
                for (int i = 0; i < stars.length; i++) {
                    float tw = 0.25f + 0.55f * (0.5f + 0.5f * (float) Math.sin(now * (2.5 + i * 0.6) + i * 1.3));
                    int sx = stars[i][0], sy = stars[i][1];
                    int sc = Theme.withAlpha(i % 3 == 0 ? 0xFFFDBA74 : 0xFFFFFFFF, tw * 0.7f);
                    g.fill(sx, sy, sx + 1, sy + 1, sc);
                    if (i % 3 == 0 && tw > 0.62f) {
                        g.fill(sx - 1, sy, sx + 2, sy + 1, Theme.withAlpha(sc, 0.35f));
                        g.fill(sx, sy - 1, sx + 1, sy + 2, Theme.withAlpha(sc, 0.35f));
                    }
                }
                // Periodic shooting star streaking across upper card
                float st = (float) ((now * 0.28) % 1.0);
                if (st < 0.35f) {
                    float p = st / 0.35f;
                    int hx = 50 + (int) Math.round(p * 145.0);
                    int hy = 4 + (int) Math.round(p * 14.0);
                    g.fill(hx - 10, hy - 1, hx, hy, Theme.withAlpha(0xFFFDBA74, (1f - p) * 0.35f));
                    g.fill(hx - 5, hy, hx, hy + 1, Theme.withAlpha(0xFFFFFFFF, (1f - p) * 0.65f));
                    g.fill(hx, hy, hx + 2, hy + 1, Theme.withAlpha(0xFFFFFFFF, (1f - p) * 0.9f));
                }
            }
            case DELTA -> {
                // Ogre: forest canopy tufts + draped vines + drifting fireflies
                int leafDark = Theme.withAlpha(0xFF14532D, 0.55f);
                int leafMid = Theme.withAlpha(0xFF22C55E, 0.30f);
                // Top-right foliage cluster
                g.fill(STREAK_W - 44, 1, STREAK_W - 2, 6, leafDark);
                g.fill(STREAK_W - 32, 6, STREAK_W - 2, 10, leafMid);
                // Draped mini vines
                int[] vineXs = {STREAK_W - 38, STREAK_W - 20, 88};
                int[] vineLens = {13, 10, 7};
                for (int i = 0; i < vineXs.length; i++) {
                    int sway = (int) Math.round(Math.sin(now * 1.8 + i) * 1.0);
                    int vx = vineXs[i] + sway;
                    g.fill(vx, 1, vx + 1, 1 + vineLens[i], Theme.withAlpha(0xFF4ADE80, 0.32f));
                    g.fill(vx - 1, 4 + i * 2, vx + 2, 6 + i * 2, Theme.withAlpha(0xFF86EFAC, 0.25f));
                }
                // Soft glowing fireflies
                for (int i = 0; i < 4; i++) {
                    float a = 0.25f + 0.55f * (0.5f + 0.5f * (float) Math.sin(now * (2.0 + i * 0.5) + i * 2.1));
                    int fx = 58 + i * 38 + (int) Math.round(Math.sin(now * 1.1 + i) * 4.0);
                    int fy = 12 + (i % 2) * 10 + (int) Math.round(Math.cos(now * 1.3 + i) * 3.0);
                    g.fill(fx - 1, fy - 1, fx + 2, fy + 2, Theme.withAlpha(0xFFBEF264, a * 0.22f));
                    g.fill(fx, fy, fx + 1, fy + 1, Theme.withAlpha(0xFFFEF08A, a * 0.85f));
                }
            }
            case CHARLIE -> {
                // Grim: rolling tidal wave base + rising glossy lagoon bubbles
                int waveDark = Theme.withAlpha(0xFF0E7490, 0.32f);
                int waveHi = Theme.withAlpha(0xFF67E8F9, 0.24f);
                for (int wx = 34; wx < STREAK_W - 2; wx += 4) {
                    int wy = STREAK_H - 9 + (int) Math.round(Math.sin(now * 3.0 + wx * 0.14) * 1.5);
                    g.fill(wx, wy, wx + 4, STREAK_H - 1, waveDark);
                    g.fill(wx, wy, wx + 4, wy + 1, waveHi);
                }
                // Rising bubbles with white glint pixels
                for (int i = 0; i < 5; i++) {
                    float bt = (float) ((now * (0.28 + i * 0.06) + i * 0.21) % 1.0);
                    int bx = 54 + i * 32 + (int) Math.round(Math.sin(now * 2.2 + i) * 2.0);
                    int by = STREAK_H - 5 - (int) Math.round(bt * (STREAK_H - 10));
                    int bs = (i % 2 == 0) ? 3 : 2;
                    float ba = (1f - bt * 0.6f) * 0.55f;
                    g.fill(bx, by, bx + bs, by + bs, Theme.withAlpha(0xFF2DD4BF, ba * 0.35f));
                    g.fill(bx, by, bx + bs, by + 1, Theme.withAlpha(0xFF67E8F9, ba));
                    g.fill(bx, by, bx + 1, by + 1, Theme.withAlpha(0xFFFFFFFF, ba * 0.95f));
                }
            }
        }
    }

    private static void drawStreakBadgeIcon(GuiGraphics g, int bx, int by, int streak, int col, Theme.SquadTheme th, double now) {
        if (streak == 0) {
            // Dormant raptor triple claw marks
            int c = Theme.mix(th.sparkBg, th.muted, 0.55f);
            for (int i = 0; i < 3; i++) {
                int ox = bx + 5 + i * 5;
                g.fill(ox + 2, by + 5, ox + 4, by + 9, c);
                g.fill(ox + 1, by + 9, ox + 3, by + 13, c);
                g.fill(ox, by + 13, ox + 2, by + 17, c);
            }
            return;
        }
        if (streak < 5) {
            // Active slash marks tinted with theme/amber
            int hi = Theme.mix(col, 0xFFFFFFFF, 0.35f);
            for (int i = 0; i < 3; i++) {
                int ox = bx + 5 + i * 5;
                g.fill(ox + 2, by + 5, ox + 4, by + 9, hi);
                g.fill(ox + 1, by + 9, ox + 3, by + 13, col);
                g.fill(ox, by + 13, ox + 2, by + 17, Theme.mix(col, th.sparkBg, 0.25f));
            }
            return;
        }
        // Apex 5+ streak: animated pixel flame inside badge
        int bob = (int) Math.round(Math.sin(now * 8.0) * 1.0);
        int outer = 0xFFEA580C;
        int mid = Theme.AMBER_GOLD;
        int core = 0xFFFFFBEB;
        g.fill(bx + 7, by + 11, bx + 15, by + 18, outer);
        g.fill(bx + 6, by + 13, bx + 16, by + 17, outer);
        g.fill(bx + 8, by + 8 + bob, bx + 14, by + 15, outer);
        g.fill(bx + 10, by + 5 + bob, bx + 13, by + 9 + bob, mid);
        g.fill(bx + 8, by + 11, bx + 14, by + 17, mid);
        g.fill(bx + 9, by + 13, bx + 13, by + 17, core);
        g.fill(bx + 10, by + 10 + bob, bx + 12, by + 13, core);
    }

    public static void drawTaxCard(GuiGraphics g, Minecraft mc, int x, int y, ProfitTracker pt, double pct, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        Theme.SquadTheme th = Theme.active();
        drawCardFrame(g, 0, 0, TAX_W, TAX_H, Theme.INGEN_RED, th);
        g.drawString(mc.font, "FENCE TAX (" + String.format("%.1f", pct) + "%)", 8, 6, Theme.INGEN_RED, false);
        g.drawString(mc.font, Money.format(pt.getTaxTotal()), 8, 19, Theme.CREAM_TEXT, false);
        g.pose().popMatrix();
    }

    private static void drawCardFrame(GuiGraphics g, int x, int y, int w, int h, int accent, Theme.SquadTheme th) {
        g.fill(x, y, x + w, y + h, th.bg);
        g.fill(x, y, x + 3, y + h, accent);
        g.fill(x, y, x + w, y + 1, th.border);
        g.fill(x, y + h - 1, x + w, y + h, th.border);
        g.fill(x + w - 1, y, x + w, y + h, th.border);
    }

    private static void drawCornerTexture(GuiGraphics g, Theme.SquadTheme th, boolean isDown) {
        if (isDown) {
            int col = Theme.mix(th.bg, Theme.INGEN_RED, 0.40f);
            for (int i = 0; i < 4; i++) {
                int sx = PROFIT_W - 46 + i * 10;
                g.fill(sx, 1, sx + 5, 4, col);
            }
            return;
        }
        switch (th) {
            case BLUE -> {
                int col = Theme.mix(th.bg, th.accent, 0.16f);
                for (int i = 0; i < 3; i++) {
                    int sx = PROFIT_W - 38 + i * 9;
                    g.fill(sx, 4, sx + 2, 18, col);
                }
            }
            case ECHO -> {
                int col = Theme.mix(th.bg, th.accent, 0.16f);
                for (int i = 0; i < 4; i++) {
                    int sx = PROFIT_W - 48 + i * 12;
                    g.fill(sx, 2, sx + 6, 16, col);
                }
            }
            case DELTA -> {
                int col = Theme.mix(th.bg, th.accent, 0.18f);
                g.fill(PROFIT_W - 22, 3, PROFIT_W - 6, 5, col);
                g.fill(PROFIT_W - 14, 6, PROFIT_W - 4, 8, col);
            }
            case CHARLIE -> {
                int col = Theme.mix(th.bg, th.accent, 0.16f);
                g.fill(PROFIT_W - 36, 4, PROFIT_W - 12, 6, col);
            }
        }
    }

    private static void drawSparklineThemeBg(GuiGraphics g, int x, int y, int w, int h, Theme.SquadTheme th, double now) {
        int ix = x + 1, iy = y + 1, iw = w - 2, ih = h - 2;
        switch (th) {
            case BLUE -> {
                // Velo (Flashy Meteors): fiery twilight sky wash + blazing meteor trails + impact sparks
                g.fill(ix, iy + ih - 8, ix + iw, iy + ih, Theme.withAlpha(0xFF9A3412, 0.30f));
                g.fill(ix, iy + ih - 4, ix + iw, iy + ih, Theme.withAlpha(0xFFEA580C, 0.25f));
                for (int i = 0; i < 4; i++) {
                    float mp = (float) ((now * (0.55 + i * 0.14) + i * 0.29) % 1.0);
                    int startX = ix + 4 + (i * 19) % Math.max(12, iw - 24);
                    int hx = startX + Math.round(mp * 36f);
                    int hy = iy + 1 + Math.round(mp * (ih - 3f));
                    if (hx > ix + 1 && hx < ix + iw - 1 && hy > iy + 1 && hy < iy + ih) {
                        float fade = 1f - mp * 0.65f;
                        // Long fiery tail: orange -> amber -> white-hot core
                        g.fill(hx - 10, hy - 5, hx - 5, hy - 3, Theme.withAlpha(0xFFEA580C, fade * 0.45f));
                        g.fill(hx - 6, hy - 3, hx - 2, hy - 1, Theme.withAlpha(0xFFFB923C, fade * 0.72f));
                        g.fill(hx - 3, hy - 1, hx, hy, Theme.withAlpha(0xFFFEF08A, fade * 0.90f));
                        g.fill(hx - 1, hy - 1, hx + 2, hy + 2, Theme.withAlpha(0xFFFFFFFF, fade * 0.95f));
                    }
                    // Impact flash near bottom edge
                    if (mp > 0.85f) {
                        int fx = startX + 34;
                        float fp = 1f - (mp - 0.85f) / 0.15f;
                        if (fx > ix && fx < ix + iw - 2) {
                            g.fill(fx - 3, iy + ih - 3, fx + 4, iy + ih, Theme.withAlpha(0xFFFEF08A, fp * 0.65f));
                        }
                    }
                }
                for (int i = 0; i < 6; i++) {
                    float et = (float) ((now * (0.45 + i * 0.08) + i * 0.19) % 1.0);
                    int ex = ix + 6 + ((i * 13) % Math.max(10, iw - 10));
                    int ey = iy + ih - 2 - Math.round(et * (ih - 4));
                    g.fill(ex, ey, ex + 1, ey + 1, Theme.withAlpha(i % 2 == 0 ? 0xFFFDE047 : 0xFFFB923C, (1f - et) * 0.85f));
                }
            }
            case ECHO -> {
                // Star (Flashy Space): nebula glow bands + ringed planet + cross-glint stars + twin shooting stars
                g.fill(ix, iy, ix + iw, iy + ih, Theme.withAlpha(0xFF070416, 0.60f));
                g.fill(ix + 10, iy, ix + iw - 18, iy + 11, Theme.withAlpha(0xFF581C87, 0.28f));
                g.fill(ix + 24, iy + 8, ix + iw - 6, iy + ih - 4, Theme.withAlpha(0xFF9A3412, 0.20f));
                // Glowing ringed planet top-left
                g.fill(ix + 4, iy + 2, ix + 13, iy + 11, Theme.withAlpha(0xFFFB923C, 0.22f));
                g.fill(ix + 6, iy + 4, ix + 11, iy + 9, Theme.withAlpha(0xFFFB923C, 0.78f));
                g.fill(ix + 7, iy + 5, ix + 10, iy + 8, Theme.withAlpha(0xFFFDE68A, 0.68f));
                g.fill(ix + 3, iy + 6, ix + 14, iy + 7, Theme.withAlpha(0xFFFEF08A, 0.72f));
                g.fill(ix + 4, iy + 7, ix + 13, iy + 8, Theme.withAlpha(0xFFFB923C, 0.45f));
                // Twinkling stars + cross glints
                int[][] stars = {{22, 5}, {36, 12}, {48, 4}, {62, 10}, {72, 6}, {26, 20}, {52, 18}, {68, 21}};
                for (int i = 0; i < stars.length; i++) {
                    float tw = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(now * (3.2 + i * 0.6) + i * 1.4));
                    int sx = ix + stars[i][0];
                    int sy = iy + stars[i][1];
                    if (sx < ix + iw - 1 && sy < iy + ih - 1) {
                        int sc = i % 2 == 0 ? 0xFFFFFFFF : 0xFFFDBA74;
                        g.fill(sx, sy, sx + 1, sy + 1, Theme.withAlpha(sc, tw * 0.92f));
                        if (i % 3 == 0 && tw > 0.55f) {
                            g.fill(sx - 1, sy, sx + 2, sy + 1, Theme.withAlpha(sc, tw * 0.45f));
                            g.fill(sx, sy - 1, sx + 1, sy + 2, Theme.withAlpha(sc, tw * 0.45f));
                        }
                    }
                }
                // Twin blazing shooting stars
                for (int k = 0; k < 2; k++) {
                    float st = (float) ((now * (0.42 + k * 0.11) + k * 0.5) % 1.0);
                    if (st < 0.42f) {
                        float sp = st / 0.42f;
                        int hx = ix + 14 + k * 12 + Math.round(sp * (iw - 22));
                        int hy = iy + 2 + k * 6 + Math.round(sp * 11f);
                        g.fill(hx - 10, hy - 2, hx - 4, hy - 1, Theme.withAlpha(0xFFFDBA74, (1f - sp) * 0.48f));
                        g.fill(hx - 5, hy - 1, hx, hy, Theme.withAlpha(0xFFFDE68A, (1f - sp) * 0.78f));
                        g.fill(hx, hy, hx + 2, hy + 1, Theme.withAlpha(0xFFFFFFFF, (1f - sp) * 0.95f));
                    }
                }
            }
            case DELTA -> {
                // Ogre (Flashy Forest): golden sunbeams + lush canopy + swaying vines + glowing fireflies
                for (int r = 0; r < 2; r++) {
                    int rx = ix + 14 + r * 30;
                    for (int dy = 0; dy < ih; dy += 2) {
                        int sx = rx + dy / 3;
                        if (sx < ix + iw - 4) {
                            g.fill(sx, iy + dy, sx + 5, Math.min(iy + ih, iy + dy + 2), Theme.withAlpha(0xFFBEF264, 0.08f));
                        }
                    }
                }
                // Multi-layer canopy silhouettes
                g.fill(ix + 1, iy + ih - 7, ix + 15, iy + ih, Theme.withAlpha(0xFF052E16, 0.72f));
                g.fill(ix + 3, iy + ih - 11, ix + 12, iy + ih - 7, Theme.withAlpha(0xFF15803D, 0.58f));
                g.fill(ix + 5, iy + ih - 13, ix + 10, iy + ih - 11, Theme.withAlpha(0xFF4ADE80, 0.35f));
                g.fill(ix + iw - 17, iy + ih - 8, ix + iw - 1, iy + ih, Theme.withAlpha(0xFF052E16, 0.72f));
                g.fill(ix + iw - 14, iy + ih - 13, ix + iw - 4, iy + ih - 8, Theme.withAlpha(0xFF15803D, 0.58f));
                g.fill(ix + iw - 11, iy + ih - 15, ix + iw - 7, iy + ih - 13, Theme.withAlpha(0xFF4ADE80, 0.38f));
                // Swaying lush vines
                int sway = (int) Math.round(Math.sin(now * 2.2) * 1.2);
                int[] vxs = {ix + 12, ix + 34, ix + iw - 18};
                int[] vls = {9, 6, 8};
                for (int i = 0; i < vxs.length; i++) {
                    int vx = vxs[i] + (i % 2 == 0 ? sway : -sway);
                    g.fill(vx, iy, vx + 1, iy + vls[i], Theme.withAlpha(0xFF4ADE80, 0.55f));
                    g.fill(vx - 1, iy + vls[i] - 3, vx + 2, iy + vls[i] - 1, Theme.withAlpha(0xFF86EFAC, 0.45f));
                }
                // Bright haloed fireflies
                for (int i = 0; i < 5; i++) {
                    float a = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(now * (2.6 + i * 0.5) + i * 1.7));
                    int fx = ix + 10 + i * 14 + (int) Math.round(Math.sin(now * 1.5 + i) * 3.0);
                    int fy = iy + 6 + (i % 3) * 6 + (int) Math.round(Math.cos(now * 1.7 + i) * 2.0);
                    g.fill(fx - 1, fy - 1, fx + 2, fy + 2, Theme.withAlpha(0xFFBEF264, a * 0.32f));
                    g.fill(fx, fy, fx + 1, fy + 1, Theme.withAlpha(0xFFFEF08A, a * 0.95f));
                }
            }
            case CHARLIE -> {
                // Grim (Flashy Ocean): shimmering caustic rays + dual-layer glowing waves + glossy bubbles
                for (int r = 0; r < 3; r++) {
                    int rx = ix + 8 + r * 24 + (int) Math.round(Math.sin(now * 1.6 + r) * 3.0);
                    for (int dy = 0; dy < ih - 6; dy += 2) {
                        int sx = rx + dy / 4;
                        if (sx < ix + iw - 3) {
                            g.fill(sx, iy + dy, sx + 3, Math.min(iy + ih, iy + dy + 2), Theme.withAlpha(0xFF67E8F9, 0.08f));
                        }
                    }
                }
                // Back deep wave + front bright glowing crest
                for (int wx = 0; wx < iw; wx += 3) {
                    int wy1 = iy + ih - 8 + (int) Math.round(Math.sin(now * 2.8 + wx * 0.20) * 1.5);
                    int wy2 = iy + ih - 5 + (int) Math.round(Math.sin(now * 4.0 + wx * 0.26 + 1.4) * 1.4);
                    g.fill(ix + wx, wy1, Math.min(ix + iw, ix + wx + 3), iy + ih, Theme.withAlpha(0xFF0E7490, 0.45f));
                    g.fill(ix + wx, wy2, Math.min(ix + iw, ix + wx + 3), iy + ih, Theme.withAlpha(0xFF0891B2, 0.58f));
                    g.fill(ix + wx, wy2, Math.min(ix + iw, ix + wx + 3), wy2 + 1, Theme.withAlpha(0xFFA5F3FC, 0.62f));
                }
                // Larger rising glossy bubbles
                for (int i = 0; i < 6; i++) {
                    float bt = (float) ((now * (0.36 + i * 0.07) + i * 0.18) % 1.0);
                    int bx = ix + 8 + i * 12 + (int) Math.round(Math.sin(now * 2.3 + i) * 2.0);
                    int by = iy + ih - 4 - Math.round(bt * (ih - 6));
                    int bs = i % 2 == 0 ? 3 : 2;
                    float ba = (1f - bt * 0.45f) * 0.80f;
                    g.fill(bx, by, bx + bs, by + bs, Theme.withAlpha(0xFF2DD4BF, ba * 0.45f));
                    g.fill(bx, by, bx + bs, by + 1, Theme.withAlpha(0xFFA5F3FC, ba));
                    g.fill(bx, by, bx + 1, by + 1, Theme.withAlpha(0xFFFFFFFF, ba));
                }
            }
        }
    }

    private static void drawMiniSparkline(GuiGraphics g, int x, int y, int w, int h, Theme.SquadTheme th, int lineCol, boolean isDown) {
        // Recessed chart panel + subtle glowing top accent
        g.fill(x, y, x + w, y + h, th.sparkBg);
        g.fill(x + 1, y + 1, x + w - 1, y + 5, Theme.withAlpha(lineCol, 0.06f));
        int brd = Theme.mix(th.sparkBg, lineCol, 0.42f);
        g.fill(x, y, x + w, y + 1, brd);
        g.fill(x, y + h - 1, x + w, y + h, brd);
        g.fill(x, y, x + 1, y + h, brd);
        g.fill(x + w - 1, y, x + w, y + h, brd);

        // Per-theme ambient world backdrop (meteors / space / forest / ocean)
        double nowFx = System.currentTimeMillis() / 1000.0;
        drawSparklineThemeBg(g, x, y, w, h, th, nowFx);

        // Soft horizontal dashed gridlines (25%, 50%, 75%)
        for (int gi = 1; gi < 4; gi++) {
            int gy = y + (h * gi) / 4;
            for (int dx = 3; dx < w - 3; dx += 5) {
                g.fill(x + dx, gy, Math.min(x + w - 2, x + dx + 2), gy + 1, Theme.withAlpha(0xFFFFFFFF, 0.07f));
            }
        }

        List<BalanceHistory.Point> pts = BalanceHistory.get().points;
        int n = pts.size();
        int plotL = x + 3;
        int plotR = x + w - 6;
        int plotT = y + 4;
        int plotB = y + h - 3;
        int plotW = Math.max(2, plotR - plotL);
        int plotH = Math.max(4, plotB - plotT);

        double[] vals;
        if (n >= 2) {
            int start = Math.max(0, n - 18);
            int count = n - start;
            vals = new double[count];
            for (int i = 0; i < count; i++) {
                vals[i] = pts.get(start + i).value();
            }
        } else {
            vals = isDown ? new double[]{0.0, -1.0} : new double[]{0.0, 1.0};
        }

        double mn = Double.MAX_VALUE, mx = -Double.MAX_VALUE;
        int peakIdx = 0;
        for (int i = 0; i < vals.length; i++) {
            if (vals[i] < mn) mn = vals[i];
            if (vals[i] > mx) { mx = vals[i]; peakIdx = i; }
        }
        double range = Math.max(0.01, mx - mn);
        mn -= range * 0.10;
        mx += range * 0.10;
        range = mx - mn;

        // Subtle dashed zero baseline when 0 falls inside visible range
        if (mn < 0.0 && mx > 0.0) {
            int zy = plotB - (int) Math.round(((0.0 - mn) / range) * plotH);
            zy = Math.max(plotT, Math.min(plotB - 1, zy));
            for (int dx = 2; dx < w - 2; dx += 4) {
                g.fill(x + dx, zy, Math.min(x + w - 2, x + dx + 2), zy + 1, Theme.withAlpha(Theme.AMBER_GOLD, 0.35f));
            }
        }

        int[] xs = new int[vals.length];
        int[] ys = new int[vals.length];
        for (int i = 0; i < vals.length; i++) {
            xs[i] = plotL + Math.round((i / (float) Math.max(1, vals.length - 1)) * plotW);
            double norm = (vals[i] - mn) / range;
            ys[i] = plotB - (int) Math.round(norm * plotH);
        }

        // Seamless vertical gradient fill drawn ONCE per pixel column (zero vertical seams!)
        int bottomY = y + h - 1;
        int glowCol = Theme.withAlpha(lineCol, 0.25f);
        int softHi = Theme.mix(lineCol, 0xFFFFFFFF, 0.35f);
        for (int i = 0; i < xs.length - 1; i++) {
            int x0 = xs[i], y0 = ys[i];
            int x1 = xs[i + 1], y1 = ys[i + 1];
            int spanX = Math.max(1, x1 - x0);
            int prevY = y0;
            for (int dx = 0; dx <= spanX; dx++) {
                // Skip duplicate vertex column between segments
                if (i > 0 && dx == 0) continue;
                int px = x0 + dx;
                int py = y0 + Math.round((y1 - y0) * (dx / (float) spanX));
                int colH = bottomY - py;
                if (colH > 0) {
                    // 3-band smooth vertical fade from line down to chart floor
                    int b1 = Math.min(bottomY, py + Math.max(2, colH / 3));
                    int b2 = Math.min(bottomY, py + Math.max(4, (colH * 2) / 3));
                    g.fill(px, py, px + 1, b1, Theme.withAlpha(lineCol, 0.34f));
                    if (b2 > b1) g.fill(px, b1, px + 1, b2, Theme.withAlpha(lineCol, 0.16f));
                    if (bottomY > b2) g.fill(px, b2, px + 1, bottomY, Theme.withAlpha(lineCol, 0.05f));
                }
                // Connect steep vertical jumps cleanly with crisp 1px line + faint soft glow
                int yLo = Math.min(prevY, py);
                int yHi = Math.max(prevY, py);
                if (yLo - 1 >= y + 1) g.fill(px, yLo - 1, px + 1, yLo, glowCol);
                g.fill(px, yLo, px + 1, yHi + 1, lineCol);
                if (dx % 2 == 0) g.fill(px, py, px + 1, py + 1, softHi);
                prevY = py;
            }
        }

        // Subtle peak marker dot (only when there are 3+ points)
        if (vals.length >= 3 && peakIdx > 0 && peakIdx < vals.length - 1) {
            int pkx = xs[peakIdx], pky = ys[peakIdx];
            g.fill(pkx - 1, pky - 1, pkx + 2, pky + 2, Theme.withAlpha(Theme.AMBER_GOLD, 0.38f));
            g.fill(pkx, pky, pkx + 1, pky + 1, Theme.AMBER_GOLD);
        }

        // Animated shimmer sweep racing across sparkline top border
        double now = System.currentTimeMillis() / 1000.0;
        int sweepX = x + 1 + (int) (((now * 46.0) % (w + 18)) - 10);
        int sw1 = Math.max(x + 1, sweepX);
        int sw2 = Math.min(x + w - 1, sweepX + 12);
        if (sw2 > sw1) {
            g.fill(sw1, y, sw2, y + 1, Theme.withAlpha(0xFFFFFFFF, 0.72f));
        }

        // Live pulsing radar tip ring at the latest point
        float pulse = 0.5f + 0.5f * (float) Math.sin(now * 4.5);
        int tx = xs[xs.length - 1], ty = ys[ys.length - 1];
        int r = 2 + (int) Math.round(pulse * 1.5);
        g.fill(tx - r, ty - r, tx + r + 1, ty + r + 1, Theme.withAlpha(lineCol, 0.28f * pulse + 0.08f));
        g.fill(tx - 1, ty - 1, tx + 2, ty + 2, 0xFFFFFFFF);
    }

    /**
     * Reusable animated Raptor Squad bottom strip — used by both Profit HUD cards and SettingsScreen!
     */
    public static void drawThemeCreatureStrip(GuiGraphics g, int x, int y, int w, int h, Theme.SquadTheme th, boolean large) {
        double time = System.currentTimeMillis() / 1000.0;
        String spd = JurassicPayConfig.get().swimSpeed;
        double mult = switch (spd) {
            case "Slow" -> 0.5;
            case "Fast" -> 1.6;
            case "Turbo" -> 2.4;
            default -> 1.0;
        };
        double t = time * mult;
        int gy = y + h - 3;

        switch (th) {
            case BLUE -> {
                // Electric paddock horizon + dashed track
                g.fill(x, gy, x + w, gy + 1, th.accent);
                int off = (int) ((t * 28) % 24);
                for (int dx = x - off; dx < x + w; dx += 24) {
                    int sx = Math.max(x, dx), ex = Math.min(x + w, dx + 10);
                    if (ex > sx) g.fill(sx, gy + 2, ex, gy + 3, Theme.mix(th.stripBg, th.accentSoft, 0.45f));
                }
                // Small sprinting Velociraptor "Blue"
                int span = Math.max(20, w - 30);
                int rx = x + 10 + (int) ((t * (large ? 38 : 20)) % span);
                int ry = gy - (large ? 14 : 11) + (Math.sin(t * 14) > 0 ? 0 : 1);
                // Speed lines
                g.fill(Math.max(x, rx - 14), ry + 4, rx - 2, ry + 5, Theme.withAlpha(th.accentSoft, 0.55f));
                g.fill(Math.max(x, rx - 10), ry + 7, rx - 3, ry + 8, Theme.withAlpha(th.accentSoft, 0.40f));
                int stride = (int) Math.round(Math.sin(t * 16) * 2);
                drawBlueRaptorPixel(g, rx, ry, th.accent, stride);
            }
            case ECHO -> {
                // Warm diagonal dinosaur tiger stripes
                int stripeCol = Theme.mix(th.stripBg, th.accent, 0.16f);
                for (int sx = x; sx < x + w; sx += 18) {
                    g.fill(sx, y, Math.min(x + w, sx + 7), y + h, stripeCol);
                }
                // Canyon ridge
                for (int cx = x; cx < x + w; cx += 4) {
                    int ry = gy - 2 - (int) Math.round(Math.sin(cx * 0.08) * 2 + 1);
                    g.fill(cx, ry, Math.min(x + w, cx + 4), y + h, Theme.mix(th.stripBg, 0xFFB45309, 0.6f));
                }
                // Flying pixel-art Pterodactyl
                int span = Math.max(20, w - 34);
                int px = x + 12 + (int) ((t * (large ? 34 : 18)) % span);
                int py = y + 3 + (int) Math.round(Math.sin(t * 4.5) * 2);
                int wing = Math.sin(t * 10) > 0 ? -2 : 2;
                drawPterodactylPixel(g, px, py, th.accent, wing);
            }
            case DELTA -> {
                // Rolling mossy ground
                g.fill(x, gy - 1, x + w, y + h, Theme.mix(th.stripBg, 0xFF166534, 0.72f));
                g.fill(x, gy - 1, x + w, gy, Theme.mix(th.stripBg, th.accent, 0.55f));
                // Bushes & pines spaced along strip
                for (int bx = x + 16; bx < x + w - 8; bx += 38) {
                    g.fill(bx - 5, gy - 6, bx + 5, gy - 1, 0xFF165C32);
                    g.fill(bx - 3, gy - 8, bx + 3, gy - 4, 0xFF228B4C);
                }
                // Glowing fireflies
                for (int i = 0; i < 4; i++) {
                    int fx = x + ((i * 53 + (int) (t * 8)) % Math.max(10, w - 8)) + 4;
                    int fy = y + 3 + (int) Math.round(Math.sin(t * 2.5 + i) * 2);
                    g.fill(fx, fy, fx + 2, fy + 2, 0xFFECFCCB);
                }
                // Strolling forest dino weaving around bushes
                int span = Math.max(24, w - 34);
                int dx = x + 8 + (int) ((t * (large ? 22 : 12)) % span);
                int dy = gy - 12;
                int step = (int) Math.round(Math.sin(t * 9) * 1.5);
                drawForestDinoPixel(g, dx, dy, th.accent, step);
            }
            case CHARLIE -> {
                // Two-layer teal ocean waves
                for (int wx = x; wx < x + w; wx += 4) {
                    int wave = (int) Math.round(Math.sin(wx * 0.08 + t * 2.2) * 2);
                    g.fill(wx, gy - 4 + wave, Math.min(x + w, wx + 4), y + h, Theme.mix(th.stripBg, 0xFF0E7490, 0.72f));
                }
                // Swimming pixel-art Mosasaurus (jaw, teeth, dorsal ridge, flippers & forked tail)
                int span = Math.max(28, w - 42);
                double cycle = (t * 0.14) % 2.0;
                boolean right = cycle < 1.0;
                int mx = x + 8 + (int) ((right ? cycle : 2.0 - cycle) * span);
                int my = gy - 12 + (int) Math.round(Math.sin(t * 3.0) * 1.5);
                int wag = Math.sin(t * 7.5) > 0 ? -1 : 1;
                drawMosasaurusPixel(g, mx, my, th.accent, right, wag);
                // Front translucent wave crest
                for (int wx = x; wx < x + w; wx += 4) {
                    int wave = (int) Math.round(Math.cos(wx * 0.09 - t * 2.6) * 1.5);
                    g.fill(wx, gy - 1 + wave, Math.min(x + w, wx + 4), y + h, Theme.withAlpha(0xFF0891B2, 0.55f));
                }
            }
        }
    }

    private static void drawMosasaurusPixel(GuiGraphics g, int x, int y, int body, boolean right, int wag) {
        int dark = 0xFF0F4C5C;
        int mid = 0xFF14808E;
        int belly = 0xFFCCFBF1;
        int eye = 0xFFFACC15;
        int teeth = 0xFFFFFFFF;
        int splash = 0xFFA5F3FC;
        // Local 26x11 sprite helper (auto-flips horizontally when swimming left)
        pxFlip(g, x, y, 0, 1 + wag, 2, 3, dark, right);   // upper tail fin
        pxFlip(g, x, y, 1, 2 + wag, 2, 2, mid, right);
        pxFlip(g, x, y, 0, 5 + wag, 2, 3, dark, right);   // lower tail fin
        pxFlip(g, x, y, 1, 4 + wag, 2, 2, mid, right);
        pxFlip(g, x, y, 3, 3, 4, 3, mid, right);          // tapered tail
        pxFlip(g, x, y, 5, 2, 3, 1, dark, right);
        pxFlip(g, x, y, 6, 3, 4, 3, body, right);
        pxFlip(g, x, y, 9, 2, 9, 5, body, right);         // torso
        pxFlip(g, x, y, 9, 1, 8, 1, dark, right);         // dorsal ridge
        pxFlip(g, x, y, 11, 0, 2, 1, dark, right);
        pxFlip(g, x, y, 14, 0, 2, 1, dark, right);
        pxFlip(g, x, y, 9, 6, 9, 2, belly, right);        // pale belly
        pxFlip(g, x, y, 10, 7, 3, 2, dark, right);        // back flipper
        pxFlip(g, x, y, 11, 9, 2, 1, mid, right);
        pxFlip(g, x, y, 15, 7, 3, 3, dark, right);        // front flipper
        pxFlip(g, x, y, 16, 10, 2, 1, mid, right);
        pxFlip(g, x, y, 18, 2, 3, 4, body, right);        // neck
        pxFlip(g, x, y, 18, 1, 3, 1, dark, right);
        pxFlip(g, x, y, 20, 2, 5, 2, mid, right);         // upper snout
        pxFlip(g, x, y, 21, 1, 3, 1, dark, right);
        pxFlip(g, x, y, 20, 5, 5, 1, belly, right);       // lower jaw
        pxFlip(g, x, y, 21, 4, 1, 1, teeth, right);       // teeth
        pxFlip(g, x, y, 23, 4, 1, 1, teeth, right);
        pxFlip(g, x, y, 21, 2, 1, 1, eye, right);         // golden eye
        pxFlip(g, x, y, 26, 1, 1, 1, splash, right);      // splash droplets
        pxFlip(g, x, y, 25, 0, 1, 1, splash, right);
        pxFlip(g, x, y, 4, 0, 1, 1, splash, right);
    }

    private static void pxFlip(GuiGraphics g, int x, int y, int gx, int gy, int gw, int gh, int col, boolean right) {
        int sx = right ? x + gx : x + (26 - gx - gw);
        g.fill(sx, y + gy, sx + gw, y + gy + gh, col);
    }

    private static void drawBlueRaptorPixel(GuiGraphics g, int x, int y, int stripe, int stride) {
        int slate = 0xFF475F76;
        int dark = 0xFF2C3E50;
        int belly = 0xFF9FB6C8;
        // Long balanced tail with Blue stripe tip
        g.fill(x - 8, y + 4, x - 3, y + 5, dark);
        g.fill(x - 6, y + 5, x - 1, y + 6, slate);
        g.fill(x - 4, y + 4, x - 2, y + 5, stripe);
        g.fill(x - 1, y + 4, x + 3, y + 7, slate);
        // Torso + belly + Blue's electric racing stripe
        g.fill(x + 2, y + 3, x + 10, y + 7, slate);
        g.fill(x + 3, y + 6, x + 9, y + 8, belly);
        g.fill(x + 1, y + 4, x + 9, y + 5, stripe);
        g.fill(x + 9, y + 3, x + 11, y + 4, stripe);
        // Small clawed forearm
        g.fill(x + 8, y + 6, x + 11, y + 7, dark);
        g.fill(x + 11, y + 7, x + 12, y + 8, 0xFFE2E8F0);
        // Neck & sleek raptor head
        g.fill(x + 9, y + 1, x + 12, y + 4, slate);
        g.fill(x + 10, y, x + 16, y + 3, slate);
        g.fill(x + 11, y, x + 15, y + 1, stripe);     // crown stripe
        g.fill(x + 13, y + 1, x + 14, y + 2, Theme.AMBER_GOLD); // golden eye
        g.fill(x + 12, y + 3, x + 16, y + 4, dark);   // jaw
        // Sprinting legs with sickle claws
        g.fill(x + 2 + stride, y + 7, x + 4 + stride, y + 10, dark);
        g.fill(x + 2 + stride, y + 10, x + 5 + stride, y + 11, slate);
        g.fill(x + 6 - stride, y + 7, x + 8 - stride, y + 10, dark);
        g.fill(x + 6 - stride, y + 10, x + 9 - stride, y + 11, slate);
    }

    private static void drawPterodactylPixel(GuiGraphics g, int x, int y, int accent, int wing) {
        int body = 0xFF9A3412;
        int dark = 0xFF7C2D12;
        int crest = 0xFFFDE047;
        // Back wing membrane (anchored cleanly to body)
        g.fill(x - 2, y + 2 + (wing / 2), x + 4, y + 4, dark);
        g.fill(x - 5, y + 1 + wing, x - 1, y + 3 + (wing / 2), accent);
        // Sleek body
        g.fill(x + 2, y + 3, x + 10, y + 6, body);
        g.fill(x + 1, y + 4, x + 3, y + 5, dark);     // tail nub
        // Front wing membrane arching up/down
        g.fill(x + 4, y + 1 - wing, x + 11, y + 3 - wing, accent);
        g.fill(x + 6, y - wing, x + 10, y + 1 - wing, crest);
        // Head crest, eye & long beak
        g.fill(x + 9, y + 1, x + 12, y + 3, dark);    // rear crest
        g.fill(x + 10, y + 2, x + 14, y + 5, body);
        g.fill(x + 12, y + 2, x + 13, y + 3, 0xFFFFFBEB); // eye
        g.fill(x + 14, y + 3, x + 19, y + 4, crest);  // sharp beak
        g.fill(x + 14, y + 4, x + 17, y + 5, accent);
    }

    private static void drawForestDinoPixel(GuiGraphics g, int x, int y, int lightGreen, int step) {
        int dark = 0xFF14532D;
        int mid = 0xFF16A34A;
        int belly = 0xFFBBF7D0;
        // Curved tail
        g.fill(x - 7, y + 5, x - 2, y + 6, dark);
        g.fill(x - 4, y + 6, x, y + 7, mid);
        // Chunky body + dorsal spots + pale belly
        g.fill(x, y + 3, x + 9, y + 7, mid);
        g.fill(x + 1, y + 2, x + 3, y + 3, dark);
        g.fill(x + 5, y + 2, x + 7, y + 3, dark);
        g.fill(x + 1, y + 6, x + 8, y + 8, belly);
        g.fill(x + 2, y + 4, x + 7, y + 5, lightGreen);
        // Upright neck & friendly rounded head
        g.fill(x + 8, y + 1, x + 11, y + 5, mid);
        g.fill(x + 9, y, x + 15, y + 3, lightGreen);
        g.fill(x + 12, y + 1, x + 13, y + 2, Theme.AMBER_GOLD); // eye
        g.fill(x + 10, y + 3, x + 14, y + 4, dark);             // smile/jaw
        // Strolling legs
        g.fill(x + 1 + step, y + 8, x + 3 + step, y + 11, dark);
        g.fill(x + 6 - step, y + 8, x + 8 - step, y + 11, dark);
    }

    public static void drawGiveawayCard(GuiGraphics g, Minecraft mc, int x, int y, float scale) {
        GiveawayManager gm = GiveawayManager.get();
        Theme.SquadTheme th = Theme.active();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);

        // Dark translucent floating panel matching reference screenshot
        g.fill(0, 0, GIVEAWAY_W, GIVEAWAY_H, 0xCC12171D);
        // Header strip
        g.fill(0, 0, GIVEAWAY_W, 17, 0xCC24292E);
        String title = gm.hudTitle == null || gm.hudTitle.isBlank() ? "Jurassic Giveaways" : gm.hudTitle;
        g.drawString(mc.font, title, 7, 5, 0xFFFFFFFF, false);

        // Clock icon + live timer on right
        String timer = gm.getRemainingTimerText();
        int tx = GIVEAWAY_W - mc.font.width(timer) - 7;
        g.fill(tx - 11, 4, tx - 3, 12, Theme.AMBER_GOLD);
        g.fill(tx - 9, 6, tx - 5, 10, 0xFF1E3A8A);
        g.drawString(mc.font, timer, tx, 5, 0xFFFFFFFF, false);

        // Cyan/accent shrinking progress bar under header
        float prog = gm.getTimerProgress();
        g.fill(0, 17, GIVEAWAY_W, 19, 0x6638BDF8);
        g.fill(0, 17, Math.max(2, Math.round(GIVEAWAY_W * prog)), 19, th.accent);

        // Game icon + name (left) and gold bar + Prize (right)
        g.fill(7, 25, 14, 30, gm.selectedGame.category.color);
        g.fill(9, 23, 12, 25, Theme.AMBER_GOLD);
        g.drawString(mc.font, gm.selectedGame.title, 18, 24, Theme.CREAM_TEXT, false);

        String pz = gm.prize == null || gm.prize.isBlank() ? "50M" : gm.prize;
        if (pz.length() > 10) pz = pz.substring(0, 10);
        int px = GIVEAWAY_W - mc.font.width(pz) - 7;
        g.fill(px - 11, 25, px - 3, 30, Theme.AMBER_GOLD);
        g.fill(px - 10, 26, px - 4, 28, 0xFFFFFCE8);
        g.drawString(mc.font, pz, px, 24, Theme.AMBER_GOLD, false);

        // Green left-bar "!join <ingame name>" pill
        g.fill(7, 36, GIVEAWAY_W - 7, 50, 0x5522422B);
        g.fill(7, 36, 9, 50, Theme.JUNGLE_GREEN);
        String kw = gm.joinWord == null || gm.joinWord.isBlank() ? "!join" : gm.joinWord;
        g.drawString(mc.font, kw, 14, 40, Theme.JUNGLE_GREEN, false);
        g.drawString(mc.font, gm.joinByIgn ? " <ingame name>" : " (chat)", 14 + mc.font.width(kw), 40, 0xFFD1D5DB, false);

        // Live entrant status header
        g.fill(7, 53, GIVEAWAY_W - 7, 54, 0x33FFFFFF);
        g.fill(8, 59, 11, 62, Theme.JUNGLE_GREEN);
        String st = gm.entrants.isEmpty() ? "Be the first to join!" : ("LATEST JOINED (" + gm.entrants.size() + ")");
        g.drawString(mc.font, st, 15, 57, gm.entrants.isEmpty() ? 0xFFD1D5DB : th.accentSoft, false);

        // Latest 5 joined entrants (most recent at top)
        int total = gm.entrants.size();
        int shown = Math.min(5, total);
        int ry = 69;
        for (int i = 0; i < shown; i++) {
            String ign = gm.entrants.get(total - 1 - i);
            float fx = gm.getJoinEffectAlpha(ign);
            if (fx > 0.02f) {
                // Pulsing electric-blue glow + bright cyan sweep bar on newly joined username
                int bgAlpha = Math.min(180, Math.round(fx * 135f));
                int bgCol = (bgAlpha << 24) | 0x0EA5E9;
                g.fill(6, ry - 1, GIVEAWAY_W - 6, ry + 9, bgCol);
                g.fill(6, ry - 1, 8, ry + 9, Theme.withAlpha(0xFF38BDF8, Math.min(1f, fx + 0.2f)));
                int sweepX = 8 + (int) (((System.currentTimeMillis() / 6) % Math.max(20, GIVEAWAY_W - 24)));
                g.fill(sweepX, ry - 1, Math.min(GIVEAWAY_W - 6, sweepX + 10), ry + 9, Theme.withAlpha(0xFFBAE6FD, fx * 0.45f));
            } else if (i == 0) {
                g.fill(6, ry - 1, GIVEAWAY_W - 6, ry + 9, 0x2238BDF8);
            }
            gm.drawSkinHead(g, ign, 10, ry, 1);
            String disp = ign.length() > 16 ? ign.substring(0, 16) : ign;
            int nameCol = fx > 0.15f ? 0xFF7DD3FC : (i == 0 ? Theme.AMBER_GOLD : 0xFFE5E7EB);
            g.drawString(mc.font, disp, 21, ry, nameCol, false);
            String tag = i == 0 ? "NEW" : ("#" + (total - i));
            int tagCol = fx > 0.15f ? 0xFFFFFFFF : (i == 0 ? Theme.JUNGLE_GREEN : 0xFF94A3B8);
            g.drawString(mc.font, tag, GIVEAWAY_W - mc.font.width(tag) - 8, ry, tagCol, false);
            ry += 10;
        }

        g.pose().popMatrix();
    }
}
