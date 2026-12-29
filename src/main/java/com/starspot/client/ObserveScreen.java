package com.starspot.client;

import com.starspot.Net;
import com.starspot.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** The readout: spectrum, signal trace and your designation. */
public class ObserveScreen extends Screen {
    private static final int W = 260, H = 224;
    private final Net.Observe data;
    private final long opened = System.currentTimeMillis();
    private final double error = Math.random() * 2 - 1;
    private int type, size, anomaly;

    private ObserveScreen(Net.Observe data) {
        super(Component.literal(data.radio() ? "Radio receiver" : "Optical telescope"));
        this.data = data;
    }

    public static void open(Net.Observe data) {
        Minecraft.getInstance().setScreen(new ObserveScreen(data));
    }

    @Override
    protected void init() {
        int x = (width - W) / 2, y = (height - H) / 2;
        String[] types = data.star() ? Targets.STAR_TYPES : Targets.BODY_TYPES;
        addRenderableWidget(Button.builder(Component.literal("Type: " + types[type]), b -> {
            type = (type + 1) % types.length;
            b.setMessage(Component.literal("Type: " + types[type]));
        }).bounds(x, y + 176, 128, 20).build());
        if (data.star()) {
            addRenderableWidget(Button.builder(Component.literal("Size: " + Targets.SIZES[size]), b -> {
                size = (size + 1) % Targets.SIZES.length;
                b.setMessage(Component.literal("Size: " + Targets.SIZES[size]));
            }).bounds(x + 132, y + 176, 128, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Anomaly: " + Targets.ANOMALIES[anomaly]), b -> {
            anomaly = (anomaly + 1) % Targets.ANOMALIES.length;
            b.setMessage(Component.literal("Anomaly: " + Targets.ANOMALIES[anomaly]));
        }).bounds(x, y + 200, 172, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Log it"), b -> {
            PacketDistributor.sendToServer(new Net.Answer(type, size, anomaly));
            onClose();
        }).bounds(x + 176, y + 200, 84, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = (width - W) / 2, y = (height - H) / 2;
        long now = System.currentTimeMillis();

        // Better instruments integrate faster and read cleaner.
        double q = Math.min(1.0, (now - opened) / (6000.0 / data.tier()));
        double noise = (1 - 0.8 * q) / (1 + data.margin());

        g.drawString(font, title.getString() + " (tier " + data.tier() + ")", x, y, 0xFFFFBD4A);
        g.drawString(font, q < 1 ? "Integrating " + (int) (q * 100) + "%" : "Signal locked", x + 160, y, 0xFF97A3C9);

        double estimate = data.temp() * (1 + error * 0.15 * noise);
        g.drawString(font, "Temperature: about " + Math.round(estimate) + " K", x, y + 14, 0xFFFFFFFF);

        // Spectrum for stars, a written readout for everything else
        g.fill(x, y + 28, x + W, y + 100, 0xFF060A18);
        if (data.star()) {
            int[] half = {11, 5, 1};
            int peak = (int) Math.max(20, Math.min(240, W * (1 - Math.log(data.temp() / 2000.0) / Math.log(25))));
            for (int i = 0; i < W; i++) {
                double v = Math.exp(-Math.pow((i - peak) / 80.0, 2)) * 58;
                for (int line : new int[]{65, 130, 195}) {
                    v *= 1 - 0.7 * Math.exp(-Math.pow((double) (i - line) / half[data.size()], 4));
                }
                v += jitter(i + now / 120 * 7) * noise * 9;
                int top = y + 96 - (int) Math.max(0, v);
                g.fill(x + i, top, x + i + 1, top + 2, 0xFFFFBD4A);
            }
            g.drawString(font, "hot", x + 2, y + 30, 0xFF97A3C9);
            g.drawString(font, "cool", x + W - 24, y + 30, 0xFF97A3C9);
        } else {
            g.drawCenteredString(font, "Solid object", x + W / 2, y + 48, 0xFF63D9E8);
            g.drawCenteredString(font, data.clue(), x + W / 2, y + 66, 0xFFFFFFFF);
        }

        g.drawString(font, "Signal over time", x, y + 104, 0xFF97A3C9);
        g.fill(x, y + 116, x + W, y + 170, 0xFF060A18);
        for (int i = 0; i < W; i++) {
            int p = (int) ((i + now / 40) % 260);
            double v = switch (data.anomaly()) {
                case 1 -> p % 33 < 3 ? 22 : 0;
                case 2 -> p > 80 ? 24 * Math.exp(-(p - 80) / 25.0) : 0;
                case 3 -> p % 87 < 18 ? -16 * Math.sin(Math.PI * (p % 87) / 18.0) : 0;
                case 4 -> "11011101111100000000000000".charAt(p / 10) == '1' && p % 10 < 7 ? 16 : 0;
                default -> 0;
            };
            v += jitter(i * 3 + now / 120) * (1.5 + noise * 3);
            int py = y + 143 - (int) v;
            g.fill(x + i, py, x + i + 1, py + 2, 0xFF63D9E8);
        }
    }

    private static double jitter(long n) {
        double v = Math.sin(n * 127.1) * 43758.5453;
        return (v - Math.floor(v)) * 2 - 1;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
