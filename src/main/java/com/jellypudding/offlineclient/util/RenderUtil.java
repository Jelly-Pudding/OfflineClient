package com.jellypudding.offlineclient.util;

import com.jellypudding.offlineclient.render.ClientFonts;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

public final class RenderUtil {

    public static final int MUTED_TEXT = 0xFFB0B0C0;

    // Coloured letters take the alpha of this and the colour of their own style.
    private static final int LETTER_BASE = 0xFFFFFFFF;

    private RenderUtil() {
    }

    public static void gradientText(GuiGraphicsExtractor context, Font font, String text,
                                    int x, int y, int from, int to) {
        gradientText(context, font, text, x, y, from, to, 1f);
    }

    // Alpha runs from 0 to 1.
    public static void gradientText(GuiGraphicsExtractor context, Font font, String text,
                                    int x, int y, int from, int to, float alpha) {
        gradientText(context, font, text, x, y, from, to, alpha, true);
    }

    // The drop shadow doubles up at a large scale. Big titles turn it off.
    public static void gradientText(GuiGraphicsExtractor context, Font font, String text,
                                    int x, int y, int from, int to, float alpha, boolean shadow) {
        int last = text.codePointCount(0, text.length()) - 1;
        colouredLetters(context, font, text, x, y,
            i -> ColorUtil.lerp(from, to, last <= 0 ? 0 : (float) i / last), alpha, shadow);
    }

    // Alpha fades the whole text and every colour given is solid.
    public static void colouredLetters(GuiGraphicsExtractor context, Font font, String text, int x, int y,
                                       IntUnaryOperator colorOf, float alpha, boolean shadow) {
        if (alpha < 0.05f) {
            return;
        }
        // The game reads the letters later in the frame and their colours are fixed at the call.
        int[] letters = text.codePoints().toArray();
        Style[] styles = new Style[letters.length];
        for (int i = 0; i < letters.length; i++) {
            styles[i] = Style.EMPTY.withColor(colorOf.applyAsInt(i));
        }
        FormattedCharSequence coloured = sink -> {
            for (int i = 0; i < letters.length; i++) {
                if (!sink.accept(i, styles[i], letters[i])) {
                    return false;
                }
            }
            return true;
        };
        context.guiRenderState.up();
        context.text(font, coloured, x, y, ColorUtil.fade(LETTER_BASE, alpha), shadow);
    }

    public static void gradientTextScaled(GuiGraphicsExtractor context, Font font, String text,
                                          float x, float y, int from, int to, float scale) {
        gradientTextScaled(context, font, text, x, y, from, to, scale, 1f);
    }

    public static void gradientTextScaled(GuiGraphicsExtractor context, Font font, String text,
                                          float x, float y, int from, int to, float scale, float alpha) {
        if (alpha < 0.05f) {
            return;
        }
        Matrix3x2fStack pose = context.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        gradientText(context, font, text, 0, 0, from, to, alpha, scale < 1.5f);
        pose.popMatrix();
    }

    public static void rainbowText(GuiGraphicsExtractor context, Font font, String text,
                                   float x, float y, float scale, float alpha) {
        if (alpha < 0.05f) {
            return;
        }
        Matrix3x2fStack pose = context.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        colouredLetters(context, font, text, 0, 0, ColorUtil::rainbow, alpha, true);
        pose.popMatrix();
    }

    public static void roundedRect(GuiGraphicsExtractor context, int x, int y, int x2, int y2,
                                   int radius, int color) {
        roundedRect(context, x, y, x2, y2, radius, color, true, true);
    }

    public static void roundedRect(GuiGraphicsExtractor context, int x, int y, int x2, int y2,
                                   int radius, int color, boolean roundTop, boolean roundBottom) {
        int r = radiusFor(x, y, x2, y2, radius);
        if (r <= 0) {
            context.fill(x, y, x2, y2, color);
            return;
        }
        context.fill(x, y + (roundTop ? r : 0), x2, y2 - (roundBottom ? r : 0), color);
        for (int i = 0; i < r; i++) {
            int inset = cornerInset(r, i);
            if (roundTop) {
                context.fill(x + inset, y + i, x2 - inset, y + i + 1, color);
            }
            if (roundBottom) {
                context.fill(x + inset, y2 - i - 1, x2 - inset, y2 - i, color);
            }
        }
    }

    // The middle is left alone and a see through panel stays see through.
    public static void roundedOutline(GuiGraphicsExtractor context, int x, int y, int x2, int y2,
                                      int radius, int color) {
        int r = radiusFor(x, y, x2, y2, radius);
        if (r <= 0) {
            context.fill(x, y, x2, y + 1, color);
            context.fill(x, y2 - 1, x2, y2, color);
            context.fill(x, y + 1, x + 1, y2 - 1, color);
            context.fill(x2 - 1, y + 1, x2, y2 - 1, color);
            return;
        }
        context.fill(x, y + r, x + 1, y2 - r, color);
        context.fill(x2 - 1, y + r, x2, y2 - r, color);
        for (int i = 0; i < r; i++) {
            int inset = cornerInset(r, i);
            if (i == 0) {
                context.fill(x + inset, y, x2 - inset, y + 1, color);
                context.fill(x + inset, y2 - 1, x2 - inset, y2, color);
                continue;
            }
            int step = Math.max(cornerInset(r, i - 1), inset + 1);
            context.fill(x + inset, y + i, x + step, y + i + 1, color);
            context.fill(x2 - step, y + i, x2 - inset, y + i + 1, color);
            context.fill(x + inset, y2 - i - 1, x + step, y2 - i, color);
            context.fill(x2 - step, y2 - i - 1, x2 - inset, y2 - i, color);
        }
    }

    private static int radiusFor(int x, int y, int x2, int y2, int radius) {
        return Math.min(radius, Math.min((x2 - x) / 2, (y2 - y) / 2));
    }

    private static int cornerInset(int r, int row) {
        double dy = r - row - 0.5;
        return (int) Math.ceil(r - Math.sqrt(r * r - dy * dy));
    }

    // The border goes over the fill rather than under it. Painting the border
    // colour across the whole rectangle first would hide whatever is behind.
    public static void roundedBorderedRect(GuiGraphicsExtractor context, int x, int y, int x2, int y2,
                                           int radius, int fillColor, int borderColor) {
        roundedRect(context, x, y, x2, y2, radius, fillColor);
        roundedOutline(context, x, y, x2, y2, radius, borderColor);
    }

    public static void toggle(GuiGraphicsExtractor context, int x, int y, int w, int h,
                             boolean on, int onColor, int offColor, int knobColor) {
        capsule(context, x, y, w, h, on ? onColor : offColor);
        context.guiRenderState.up();
        int knob = h - 2;
        capsule(context, on ? x + w - 1 - knob : x + 1, y + 1, knob, knob, knobColor);
    }

    // A bar that ends in two half circles. As wide as it is tall it is a disc.
    private static void capsule(GuiGraphicsExtractor context, int x, int y, int w, int h, int color) {
        double half = h / 2.0;
        for (int row = 0; row < h; row++) {
            double fromMiddle = row + 0.5 - half;
            int inset = (int) Math.round(half - Math.sqrt(half * half - fromMiddle * fromMiddle));
            context.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }

    public static final int CHEVRON_WIDTH = 6;
    public static final int CHEVRON_HEIGHT = 3;

    public static void chevron(GuiGraphicsExtractor context, int x, int y, boolean down, int color) {
        for (int i = 0; i < CHEVRON_HEIGHT; i++) {
            int row = chevronRow(y, i, down);
            context.fill(x + i, row, x + CHEVRON_WIDTH - i, row + 1, color);
        }
    }

    public static boolean overChevron(int mx, int my, int x, int y, boolean down, double reach) {
        double px = mx + 0.5;
        double py = my + 0.5;
        for (int i = 0; i < CHEVRON_HEIGHT; i++) {
            int row = chevronRow(y, i, down);
            double dx = Math.max(0, Math.max(x + i - px, px - (x + CHEVRON_WIDTH - i)));
            double dy = Math.max(0, Math.max(row - py, py - (row + 1)));
            if (dx * dx + dy * dy <= reach * reach) {
                return true;
            }
        }
        return false;
    }

    // The widest row sits at the open end.
    private static int chevronRow(int y, int i, boolean down) {
        return down ? y + i : y + CHEVRON_HEIGHT - 1 - i;
    }

    public static final int STAR_SIZE = 11;

    private static final int STAR_SAMPLES = 4;
    // Inner radius of a regular five point star as a share of the outer.
    private static final double STAR_INNER = 0.382;
    private static final double STAR_HOLLOW = 0.6;

    private static final float[] STAR_FILL = rasteriseStar(1);
    private static final float[] STAR_RING = ring(STAR_FILL, rasteriseStar(STAR_HOLLOW));

    // Each pixel carries the share of its samples inside the shape and the edges come out smooth.
    public static void star(GuiGraphicsExtractor context, int x, int y, int color, boolean filled) {
        float[] cover = filled ? STAR_FILL : STAR_RING;
        for (int row = 0; row < STAR_SIZE; row++) {
            for (int col = 0; col < STAR_SIZE; col++) {
                float share = cover[row * STAR_SIZE + col];
                if (share > 0.02f) {
                    context.fill(x + col, y + row, x + col + 1, y + row + 1,
                        ColorUtil.fade(color, share));
                }
            }
        }
    }

    private static float[] ring(float[] outer, float[] inner) {
        float[] result = new float[outer.length];
        for (int i = 0; i < outer.length; i++) {
            result[i] = Math.max(0, outer[i] - inner[i]);
        }
        return result;
    }

    private static float[] rasteriseStar(double scale) {
        double centre = STAR_SIZE / 2.0;
        double outer = centre * scale;
        double[] xs = new double[10];
        double[] ys = new double[10];
        for (int i = 0; i < xs.length; i++) {
            double angle = Math.toRadians(-90 + i * 36);
            double radius = i % 2 == 0 ? outer : outer * STAR_INNER;
            xs[i] = centre + Math.cos(angle) * radius;
            ys[i] = centre + Math.sin(angle) * radius;
        }
        float[] cover = new float[STAR_SIZE * STAR_SIZE];
        int perPixel = STAR_SAMPLES * STAR_SAMPLES;
        for (int row = 0; row < STAR_SIZE; row++) {
            for (int col = 0; col < STAR_SIZE; col++) {
                int hits = 0;
                for (int sy = 0; sy < STAR_SAMPLES; sy++) {
                    for (int sx = 0; sx < STAR_SAMPLES; sx++) {
                        double px = col + (sx + 0.5) / STAR_SAMPLES;
                        double py = row + (sy + 0.5) / STAR_SAMPLES;
                        if (insidePolygon(xs, ys, px, py)) {
                            hits++;
                        }
                    }
                }
                cover[row * STAR_SIZE + col] = (float) hits / perPixel;
            }
        }
        return cover;
    }

    // Crossing test. Works for the concave outline of a star.
    private static boolean insidePolygon(double[] xs, double[] ys, double px, double py) {
        boolean inside = false;
        for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
            boolean crosses = (ys[i] > py) != (ys[j] > py);
            if (crosses && px < (xs[j] - xs[i]) * (py - ys[i]) / (ys[j] - ys[i]) + xs[i]) {
                inside = !inside;
            }
        }
        return inside;
    }

    public static void triangle(GuiGraphicsExtractor context, double ax, double ay, double bx, double by,
                                double cx, double cy, int color) {
        int top = (int) Math.floor(Math.min(ay, Math.min(by, cy)));
        int bottom = (int) Math.ceil(Math.max(ay, Math.max(by, cy)));
        for (int row = top; row < bottom; row++) {
            double y = row + 0.5;
            double left = Double.MAX_VALUE;
            double right = -Double.MAX_VALUE;
            double[] xs = {ax, bx, cx, ax};
            double[] ys = {ay, by, cy, ay};
            for (int i = 0; i < 3; i++) {
                if ((ys[i] <= y) != (ys[i + 1] <= y)) {
                    double x = xs[i] + (y - ys[i]) * (xs[i + 1] - xs[i]) / (ys[i + 1] - ys[i]);
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                }
            }
            if (left <= right) {
                context.fill((int) Math.round(left), row, (int) Math.round(right), row + 1, color);
            }
        }
    }

    public static final int TICK_SIZE = 5;

    public static void tick(GuiGraphicsExtractor context, int x, int y, int color) {
        context.fill(x, y + 2, x + 1, y + 4, color);
        context.fill(x + 1, y + 3, x + 2, y + 5, color);
        context.fill(x + 2, y + 2, x + 3, y + 4, color);
        context.fill(x + 3, y + 1, x + 4, y + 3, color);
        context.fill(x + 4, y, x + 5, y + 2, color);
    }

    public static final int HOOK_WIDTH = 6;
    public static final int HOOK_HEIGHT = 5;

    // The arrow that points back as left top right bottom spans. It runs left and curls down
    // round to the right. The forward arrow is its mirror image.
    private static final int[][] HOOK = {{1, 0, 2, 1}, {0, 1, 5, 2}, {1, 2, 2, 3}, {5, 2, 6, 4}, {3, 4, 5, 5}};

    public static void hookArrow(GuiGraphicsExtractor context, int x, int y, boolean forward, int color) {
        for (int[] span : HOOK) {
            int left = forward ? HOOK_WIDTH - span[2] : span[0];
            int right = forward ? HOOK_WIDTH - span[0] : span[2];
            context.fill(x + left, y + span[1], x + right, y + span[3], color);
        }
    }

    public static final int LABEL_BACKGROUND = 0x90000000;

    private static final int LABEL_PAD = 2;
    // A world label loses this share of its size for every block away and keeps at least half.
    private static final double LABEL_SHRINK_PER_BLOCK = 0.01;
    private static final double SMALLEST_LABEL = 0.5;

    private static final int TOOLTIP_BORDER = 0x50FFFFFF;

    public static void label(GuiGraphicsExtractor context, Font font, double screenX, double screenY,
                             float scale, List<String> parts, List<Integer> colors) {
        label(context, font, screenX, screenY, scale, parts, colors, LABEL_BACKGROUND);
    }

    public static void label(GuiGraphicsExtractor context, Font font, double screenX, double screenY,
                             float scale, List<String> parts, List<Integer> colors, int background) {
        int width = 0;
        for (String part : parts) {
            width += font.width(part);
        }
        Matrix3x2fStack pose = context.pose();
        pose.pushMatrix();
        pose.translate((float) screenX, (float) screenY);
        pose.scale(scale, scale);
        int half = width / 2;
        context.fill(-half - LABEL_PAD, -LABEL_PAD, half + LABEL_PAD, font.lineHeight, background);
        context.guiRenderState.up();
        int x = -half;
        for (int i = 0; i < parts.size(); i++) {
            String part = parts.get(i);
            context.text(font, part, x, -1, colors.get(i), false);
            x += font.width(part);
        }
        pose.popMatrix();
    }

    public static double labelAbove(Font font, double y, float belowScale, float scale) {
        return y - LABEL_PAD * belowScale - font.lineHeight * scale;
    }

    public static double labelShrink(double distance) {
        return Math.clamp(1 - distance * LABEL_SHRINK_PER_BLOCK, SMALLEST_LABEL, 1);
    }

    private static final int CROSSHAIR_GAP = 12;

    public static void underCrosshair(GuiGraphicsExtractor context, String text, int color) {
        Font font = ClientFonts.hud();
        int x = (context.guiWidth() - font.width(text)) / 2;
        int y = context.guiHeight() / 2 + CROSSHAIR_GAP;
        context.guiRenderState.up();
        context.text(font, text, x, y, color, true);
    }

    // Paints where a box laps over anything already drawn. Writing under a
    // see through box would otherwise read through it.
    public static void cover(GuiGraphicsExtractor context, int[] over, List<int[]> under,
                             int color) {
        boolean painted = false;
        for (int[] below : under) {
            int x = Math.max(over[0], below[0]);
            int y = Math.max(over[1], below[1]);
            int x2 = Math.min(over[2], below[2]);
            int y2 = Math.min(over[3], below[3]);
            if (x2 > x && y2 > y) {
                context.fill(x, y, x2, y2, color);
                painted = true;
            }
        }
        if (painted) {
            context.guiRenderState.up();
        }
    }

    private static final String HYPHEN = "-";
    // A broken word carries at least this many letters on to its next line.
    private static final int FEWEST_CARRIED = 3;

    // Broken on spaces at the given width. A word longer than that keeps
    // its own line and overflows.
    public static List<String> wrap(Font font, String text, int room) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (font.width(candidate) > room && !line.isEmpty()) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }

    // Broken on spaces like wrap. A word longer than the width is broken as well and its line
    // ends in a hyphen.
    public static List<String> wrapBreaking(Font font, String text, int room) {
        List<String> lines = new ArrayList<>();
        for (String line : wrap(font, text, room)) {
            String rest = line;
            int cut = breakAt(font, rest, room);
            while (cut > 0) {
                lines.add(rest.substring(0, cut) + HYPHEN);
                rest = rest.substring(cut);
                cut = breakAt(font, rest, room);
            }
            lines.add(rest);
        }
        return lines;
    }

    // How many letters of a word too long for its line stay on it before the hyphen. Nought for
    // a word that fits and for one that is too short to break.
    private static int breakAt(Font font, String word, int room) {
        if (font.width(word) <= room) {
            return 0;
        }
        int cut = word.length() - FEWEST_CARRIED;
        while (cut > 0 && font.width(word.substring(0, cut) + HYPHEN) > room) {
            cut--;
        }
        return Math.max(0, cut);
    }

    // Rounded outwards to still cover every pixel it did.
    public static int[] scaled(int left, int top, int right, int bottom, float scale) {
        return new int[] {(int) (left / scale), (int) (top / scale),
            (int) Math.ceil(right / scale), (int) Math.ceil(bottom / scale)};
    }

    public static void tooltip(GuiGraphicsExtractor context, Font font, List<String> lines,
                               int mouseX, int mouseY, int screenWidth, int screenHeight,
                               int fill, int ink) {
        if (lines.isEmpty()) {
            return;
        }
        int lineHeight = font.lineHeight + 1;
        int width = 0;
        for (String line : lines) {
            width = Math.max(width, font.width(line));
        }
        int height = lines.size() * lineHeight;
        int x = mouseX + 10;
        int y = mouseY + 10;
        if (x + width + 4 > screenWidth) {
            x = Math.max(4, mouseX - width - 12);
        }
        if (y + height + 4 > screenHeight) {
            y = Math.max(4, screenHeight - height - 4);
        }
        context.guiRenderState.up();
        roundedBorderedRect(context, x - 4, y - 3, x + width + 4, y + height + 2,
            3, fill, TOOLTIP_BORDER);
        context.guiRenderState.up();
        for (int i = 0; i < lines.size(); i++) {
            context.text(font, lines.get(i), x, y + i * lineHeight, ink, false);
        }
    }

    // Horizontal hue ramp. The vanilla gradient fill only runs top to bottom.
    public static void hueBar(GuiGraphicsExtractor context, int x, int y, int width, int height) {
        int band = 3;
        for (int i = 0; i < width; i += band) {
            int end = Math.min(width, i + band);
            context.fill(x + i, y, x + end, y + height, ColorUtil.hsv(360f * i / width, 0.8f, 1f));
        }
    }
}
