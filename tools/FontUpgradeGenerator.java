import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Generates an ultra-legible, crisp non-antialiased Cyrillic + Latin pixel BitmapFont
 * using Tahoma Bold 11px (specifically hinted for razor-sharp Cyrillic pixel glyphs:
 * Ж, Ш, Щ, Ы, Д, Й, Ф, Я, Б, В) with clean 1px drop shadow and comfortable letter spacing.
 */
public class FontUpgradeGenerator {
    public static void main(String[] args) throws Exception {
        File fontsDir = new File("assets/fonts");
        fontsDir.mkdirs();

        StringBuilder chars = new StringBuilder();
        for (char ch = 32; ch <= 126; ch++) chars.append(ch);
        for (char ch = 0x0410; ch <= 0x044F; ch++) chars.append(ch);
        chars.append('\u0401').append('\u0451'); // Ё ё
        chars.append('\u00AB').append('\u00BB').append('\u2014').append('\u2116'); // « » — №

        int cellW = 16, cellH = 16, cols = 16;
        int rows = (chars.length() + cols - 1) / cols;
        int imgW = cols * cellW, imgH = rows * cellH;

        BufferedImage atlas = new BufferedImage(imgW, imgH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = atlas.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);

        // Tahoma 11 Bold has crystal-clear pixel hinting for Cyrillic at small sizes!
        Font font = new Font("Tahoma", Font.BOLD, 11);
        if (!"Tahoma".equalsIgnoreCase(font.getFamily())) {
            font = new Font(Font.SANS_SERIF, Font.BOLD, 11);
        }
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();

        StringBuilder fnt = new StringBuilder();
        fnt.append("info face=\"PixelRu\" size=11 bold=1 italic=0 charset=\"\" unicode=1 stretchH=100 smooth=0 aa=0 padding=0,0,0,0 spacing=1,1\n");
        fnt.append("common lineHeight=13 base=10 scaleW=").append(imgW).append(" scaleH=").append(imgH).append(" pages=1 packed=0\n");
        fnt.append("page id=0 file=\"pixel_ru.png\"\n");
        fnt.append("chars count=").append(chars.length()).append("\n");

        for (int i = 0; i < chars.length(); i++) {
            char ch = chars.charAt(i);
            int x = (i % cols) * cellW;
            int y = (i / cols) * cellH;
            int adv = Math.max(4, fm.charWidth(ch));
            String s = String.valueOf(ch);

            // Baseline at y + 12 keeps EVERY glyph (including Й breve at rel -11, Ё dots at rel -10,
            // and descenders + 1px drop shadow at rel +2) strictly inside y+1..y+14 with clean padding!
            g.setColor(new Color(20, 16, 30, 235));
            g.drawString(s, x + 2, y + 13);
            g.setColor(Color.WHITE);
            g.drawString(s, x + 1, y + 12);

            int gw = Math.min(cellW, adv + 3);
            int xadv = (ch == ' ') ? 4 : (adv + 1);
            // yoffset=-2 preserves the exact existing vertical baseline while exposing y+1..y+2 for Й/Ё accents.
            fnt.append(String.format(Locale.US,
                "char id=%d x=%d y=%d width=%d height=%d xoffset=0 yoffset=-2 xadvance=%d page=0 chnl=15\n",
                (int) ch, x, y + 1, gw, 14, xadv));
        }
        g.dispose();

        ImageIO.write(atlas, "png", new File(fontsDir, "pixel_ru.png"));
        try (Writer w = new OutputStreamWriter(new FileOutputStream(new File(fontsDir, "pixel_ru.fnt")), StandardCharsets.UTF_8)) {
            w.write(fnt.toString());
        }
        System.out.println("Upgraded readable Cyrillic pixel font generated (" + font.getFamily() + " 11 Bold)!");
    }
}
