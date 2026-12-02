package com.dnd.frontend.portrait;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import com.dnd.backend.PortraitCatalog;
import com.dnd.backend.PortraitCatalog.Layer;

import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;

/**
 * Builds the portrait: every layer is tinted with its color (multiply: white becomes the color,
 * greys become darker shades of it, black stays black, transparency is kept) and drawn over the previous ones.
 */
public final class PortraitRenderer {
    record Sprite(int width, int height, int[] argb) {}

    private static final Map<String, Sprite> SPRITES = new ConcurrentHashMap<>();
    private static final Sprite MISSING = new Sprite(0, 0, new int[0]);

    private PortraitRenderer() {}

    /**
     * @param prefix  from PortraitCatalog.prefix, e.g. "HUMAN_F"
     * @param values  the character's portrait values (colors by Tint.key(), variants by Layer name)
     * @param species used for the default skin color when none was chosen
     * @return the portrait, or null when there is no art for this prefix
     */
    public static Image render(String prefix, Function<String, String> values, String species) {
        if (!PortraitCatalog.hasArt(prefix)) {
            return null;
        }
        Sprite base = load(PortraitCatalog.file(prefix, Layer.BASE, 1, false));
        if (base.width() == 0 || base.height() == 0) {
            return null; // the base couldn't be read
        }
        int width = base.width();
        int height = base.height();
        int[] canvas = new int[width * height];

        for (Layer layer : Layer.values()) {
            int count = PortraitCatalog.variants(prefix, layer);
            if (count == 0) {
                continue;
            }
            String color = values.apply(layer.tint.key());
            if (color == null || color.isEmpty()) {
                color = PortraitCatalog.defaultColor(layer.tint, species);
            }
            int variant = Math.floorMod(parseVariant(values.apply(layer.name())) - 1, count) + 1;
            String file = PortraitCatalog.file(prefix, layer, variant, PortraitCatalog.isDark(color));
            drawTinted(canvas, width, height, load(file), PortraitCatalog.parseColor(color, 0xffffff));
        }

        WritableImage image = new WritableImage(width, height);
        image.getPixelWriter().setPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), canvas, 0, width);
        return image;
    }

    /** Multiplies sprite by tint (0xrrggbb) and draws it over canvas (non-premultiplied ARGB). */
    static void drawTinted(int[] canvas, int width, int height, Sprite sprite, int tint) {
        int tr = (tint >> 16) & 0xff;
        int tg = (tint >> 8) & 0xff;
        int tb = tint & 0xff;
        int w = Math.min(width, sprite.width());
        int h = Math.min(height, sprite.height());
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int src = sprite.argb()[y * sprite.width() + x];
                int sa = src >>> 24;
                if (sa == 0) {
                    continue;
                }
                int sr = ((src >> 16) & 0xff) * tr / 255;
                int sg = ((src >> 8) & 0xff) * tg / 255;
                int sb = (src & 0xff) * tb / 255;

                int i = y * width + x;
                int dst = canvas[i];
                int da = dst >>> 24;
                int keep = da * (255 - sa) / 255; // how much of what's below shows through
                int oa = sa + keep;
                int or = (sr * sa + ((dst >> 16) & 0xff) * keep) / oa;
                int og = (sg * sa + ((dst >> 8) & 0xff) * keep) / oa;
                int ob = (sb * sa + (dst & 0xff) * keep) / oa;
                canvas[i] = (oa << 24) | (or << 16) | (og << 8) | ob;
            }
        }
    }

    private static Sprite load(String path) {
        if (path == null) {
            return MISSING;
        }
        return SPRITES.computeIfAbsent(path, p -> {
            try (InputStream input = PortraitRenderer.class.getResourceAsStream(p)) {
                if (input == null) {
                    return MISSING;
                }
                Image image = new Image(input);
                int width = (int) image.getWidth();
                int height = (int) image.getHeight();
                int[] argb = new int[width * height];
                image.getPixelReader().getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), argb, 0, width);
                return new Sprite(width, height, argb);
            } catch (Exception e) {
                System.err.println("Could not load portrait piece " + p + ": " + e.getMessage());
                return MISSING;
            }
        });
    }

    private static int parseVariant(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException | NullPointerException e) {
            return 1;
        }
    }
}
