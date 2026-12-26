import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Generates crisp 16-bit pixel-art launcher icons ("Sunlit Golden Shield") for Desktop and Android mipmaps.
 */
public class IconGenerator {
    public static void main(String[] args) throws Exception {
        // Draw master 32x32 pixel-art icon cleanly with zero antialiasing
        BufferedImage base = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = base.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Color outline = c(0x1E1A2B);
        // Rounded square frame with sunlit sky & meadow backdrop
        g.setColor(outline);
        fillRoundPixel(g, 1, 1, 30, 30);

        // Sky gradient bands
        g.setColor(c(0x4E8CD4)); g.fillRect(3, 3, 26, 7);
        g.setColor(c(0x6FAEE8)); g.fillRect(3, 10, 26, 7);
        g.setColor(c(0x9BCFF5)); g.fillRect(3, 17, 26, 6);
        // Sun glow behind shield
        g.setColor(c(0xFFF6C2)); g.fillRect(20, 4, 7, 7);
        g.setColor(Color.WHITE); g.fillRect(22, 5, 4, 4);
        // Distant pine hills & grass floor
        g.setColor(c(0x478A32)); g.fillRect(3, 22, 26, 3);
        g.setColor(c(0x6DB840)); g.fillRect(3, 24, 26, 2);
        g.setColor(c(0x6E4930)); g.fillRect(3, 26, 26, 3);

        // Crisp 1px gold inner frame
        g.setColor(c(0xF5D261));
        g.fillRect(3, 2, 26, 1);
        g.fillRect(2, 3, 1, 26);
        g.setColor(c(0x8A5A1B));
        g.fillRect(3, 29, 26, 1);
        g.fillRect(29, 3, 1, 26);

        // Heroic Golden & Cobalt Heater Shield right in the center!
        int sx = 7, sy = 5;
        g.setColor(outline);
        g.fillRect(sx, sy, 18, 12);
        g.fillRect(sx + 1, sy + 12, 16, 4);
        g.fillRect(sx + 3, sy + 16, 12, 3);
        g.fillRect(sx + 5, sy + 19, 8, 2);
        g.fillRect(sx + 7, sy + 21, 4, 2);

        // Golden shield rim
        g.setColor(c(0xE8AD30));
        g.fillRect(sx + 1, sy + 1, 16, 11);
        g.fillRect(sx + 2, sy + 12, 14, 4);
        g.fillRect(sx + 4, sy + 16, 10, 3);
        g.fillRect(sx + 6, sy + 19, 6, 2);
        g.fillRect(sx + 8, sy + 21, 2, 1);

        // Bright gold top-left shine
        g.setColor(c(0xFFF07C));
        g.fillRect(sx + 1, sy + 1, 16, 2);
        g.fillRect(sx + 1, sy + 1, 2, 11);

        // Royal cobalt inner field
        g.setColor(c(0x2F5AA8));
        g.fillRect(sx + 3, sy + 3, 12, 9);
        g.fillRect(sx + 4, sy + 12, 10, 4);
        g.fillRect(sx + 6, sy + 16, 6, 3);
        g.fillRect(sx + 8, sy + 19, 2, 1);
        // Lighter blue left facet
        g.setColor(c(0x487AD1));
        g.fillRect(sx + 3, sy + 3, 6, 9);
        g.fillRect(sx + 4, sy + 12, 5, 4);
        g.fillRect(sx + 6, sy + 16, 3, 3);

        // Golden sun-cross emblem in center
        g.setColor(c(0xFFF07C));
        g.fillRect(sx + 8, sy + 4, 2, 14);
        g.fillRect(sx + 4, sy + 8, 10, 2);
        g.setColor(Color.WHITE);
        g.fillRect(sx + 8, sy + 8, 2, 2);

        g.dispose();

        // Save Desktop icons
        saveScaled(base, 32, new File("assets/sprites/icon_32.png"));
        saveScaled(base, 64, new File("assets/sprites/icon_64.png"));
        saveScaled(base, 128, new File("assets/sprites/icon_128.png"));

        // Save Android mipmap launcher icons
        saveScaled(base, 48,  new File("android/src/main/res/mipmap-mdpi/ic_launcher.png"));
        saveScaled(base, 72,  new File("android/src/main/res/mipmap-hdpi/ic_launcher.png"));
        saveScaled(base, 96,  new File("android/src/main/res/mipmap-xhdpi/ic_launcher.png"));
        saveScaled(base, 144, new File("android/src/main/res/mipmap-xxhdpi/ic_launcher.png"));
        saveScaled(base, 192, new File("android/src/main/res/mipmap-xxxhdpi/ic_launcher.png"));

        System.out.println("Pixel-art app icons generated for Desktop and Android!");
    }

    private static void fillRoundPixel(Graphics2D g, int x, int y, int w, int h) {
        g.fillRect(x + 2, y, w - 4, h);
        g.fillRect(x + 1, y + 1, w - 2, h - 2);
        g.fillRect(x, y + 2, w, h - 4);
    }

    private static void saveScaled(BufferedImage src, int size, File out) throws Exception {
        out.getParentFile().mkdirs();
        BufferedImage dst = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, size, size, null);
        g.dispose();
        ImageIO.write(dst, "png", out);
    }

    private static Color c(int rgb) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255);
    }
}
