package com.grioteproject.platform.seo.infra.image;

import com.grioteproject.platform.seo.domain.model.SeoPage;
import com.grioteproject.platform.seo.domain.port.ShareImages;

import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.TextAttribute;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The title beside the book of the work, in the colours and the typeface of the site. */
@Component
class BookShareImages implements ShareImages {

    private static final int WIDTH = 1200;
    private static final int HEIGHT = 630;
    private static final int LEFT = 78;
    private static final int TEXT_WIDTH = 640;

    private static final Color INK = new Color(0x111318);
    private static final Color ORANGE = new Color(0xd9552b);
    private static final Color SOFT = new Color(255, 255, 255, 175);

    /** Colour of the panel, colour of the book on it. */
    private static final Color[][] TONES = {
            {new Color(0xd9552b), new Color(0x111318)},
            {new Color(0x14463a), new Color(0xe9dfcf)},
            {new Color(0x2c3350), new Color(0xd9552b)},
            {new Color(0xe9dfcf), new Color(0x14463a)},
    };

    /** The logo, bar by bar, on a square of 64: x, y, height. */
    private static final double[][] LOGO = {
            {6, 19.2, 25.5}, {11.1, 12.5, 16}, {11.1, 35.5, 16}, {16.2, 8.5, 10}, {16.2, 45.5, 10}, {21.3, 6.2, 8.2},
            {21.3, 49.5, 8.2}, {26.4, 5, 7.8}, {26.4, 51.2, 7.8}, {31.5, 4.8, 7.8}, {31.5, 21, 7.8}, {31.5, 51.5, 7.8},
            {36.6, 5.2, 8.2}, {36.6, 20.2, 7.8}, {36.6, 50.5, 8.2}, {41.7, 7, 9}, {41.7, 21, 8.5}, {41.7, 48, 9},
            {46.8, 10.2, 8}, {46.8, 23.5, 30.2}, {51.9, 29, 19.2}};

    private final Font medium = font("Geist-Medium.ttf");
    private final Font bold = font("Geist-Bold.ttf");

    @Override
    public byte[] draw(SeoPage page) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setColor(INK);
            g.fillRect(0, 0, WIDTH, HEIGHT);
            Color[] tone = TONES[Math.floorMod(page.title().hashCode(), TONES.length)];
            panel(g, tone[0]);
            book(g, page, tone[1]);
            words(g, page);
            return jpeg(image);
        } finally {
            g.dispose();
        }
    }

    /** The coloured side, cut at a slant, with the logo as a pattern too large to fit. */
    private void panel(Graphics2D g, Color color) {
        Path2D side = new Path2D.Double();
        side.moveTo(860, 0);
        side.lineTo(WIDTH, 0);
        side.lineTo(WIDTH, HEIGHT);
        side.lineTo(780, HEIGHT);
        side.closePath();
        g.setColor(color);
        g.fill(side);
        Shape before = g.getClip();
        g.clip(side);
        g.setColor(light(color) ? new Color(0, 0, 0, 16) : new Color(255, 255, 255, 26));
        logo(g, 730, -70, 760);
        g.setClip(before);
    }

    private void book(Graphics2D g, SeoPage page, Color color) {
        AffineTransform before = g.getTransform();
        double width = 292;
        double height = 392;
        g.translate(858, 122);
        g.rotate(Math.toRadians(5), width / 2, height / 2);
        for (int spread = 26; spread > 0; spread -= 2) {
            g.setColor(new Color(0, 0, 0, 7));
            g.fill(new RoundRectangle2D.Double(-spread + 8, -spread + 22, width + spread * 2, height + spread * 2, 30 + spread, 30 + spread));
        }
        g.setColor(new Color(0xf4efe6));
        g.fill(new RoundRectangle2D.Double(6, 7, width + 3, height, 22, 22));
        Shape cover = new RoundRectangle2D.Double(0, 0, width, height, 22, 22);
        g.setColor(color);
        g.fill(cover);
        boolean light = light(color);
        Shape clip = g.getClip();
        g.clip(cover);
        g.setColor(new Color(0, 0, 0, light ? 30 : 60));
        g.fillRect(0, 0, 14, (int) height);
        g.setColor(new Color(255, 255, 255, 60));
        g.fillRect(14, 0, 1, (int) height);
        g.setClip(clip);

        Color text = light ? INK : Color.WHITE;
        Color faint = new Color(text.getRed(), text.getGreen(), text.getBlue(), 190);
        int x = 38;
        int room = (int) width - x - 24;
        g.setColor(faint);
        g.setFont(spaced(bold, 13));
        g.drawString(kicker(page), x, 46);
        Fitted title = fit(g, page.title(), bold, 29, 17, 1, room, 8, 224);
        g.setColor(text);
        lines(g, title, x, 88);
        if (page.institution() != null) {
            Fitted place = fit(g, page.institution(), medium, 15, 15, 1, room, 2, 60);
            g.setColor(faint);
            lines(g, place, x, (int) height - 30 - (place.lines().size() - 1) * place.leading());
        }
        g.setTransform(before);
    }

    private void words(Graphics2D g, SeoPage page) {
        g.setColor(ORANGE);
        g.fillRect(0, 0, 10, HEIGHT);
        logo(g, LEFT - 5, 54, 58);
        g.setColor(Color.WHITE);
        g.setFont(bold.deriveFont(27f));
        g.drawString("GRIOTE", LEFT + 68, 82);
        g.setColor(SOFT);
        g.setFont(tracked(medium, 13, 0.32));
        g.drawString("PROJECT", LEFT + 69, 103);

        Fitted title = fit(g, page.title(), bold, 62, 34, 2, TEXT_WIDTH, 6, 268);
        int top = 172 + Math.max(0, (268 - title.lines().size() * title.leading()) / 2);
        g.setColor(ORANGE);
        g.setFont(spaced(bold, 19));
        g.drawString(kicker(page), LEFT, top);
        g.setColor(Color.WHITE);
        lines(g, title, LEFT, top + 18 + title.leading());

        int foot = 548;
        if (page.author() != null) {
            g.setColor(Color.WHITE);
            Fitted author = fit(g, page.author(), bold, 27, 27, 1, TEXT_WIDTH, 1, 40);
            lines(g, author, LEFT, foot);
        }
        g.setColor(SOFT);
        Fitted place = fit(g, page.institution() == null ? "griote-project.org" : page.institution(), medium, 21, 21, 1, TEXT_WIDTH, 1, 30);
        lines(g, place, LEFT, foot + 34);
    }

    private static String kicker(SeoPage page) {
        String kind = switch (page.kind()) {
            case DEPOT -> page.research() ? "Publication" : "Mémoire de master";
            case ARTICLE -> "Blog";
            case ANNOUNCEMENT -> "Annonce";
        };
        return Stream.of(kind, page.year() == null ? null : page.year().toString()).filter(part -> part != null)
                .collect(Collectors.joining("  ·  ")).toUpperCase(java.util.Locale.FRENCH);
    }

    private record Fitted(Font font, List<String> lines, int leading) {
    }

    /** The largest size at which the text holds in the room given; past the smallest one, it is cut with an ellipsis. */
    private static Fitted fit(Graphics2D g, String text, Font face, int largest, int smallest, int step, int width, int maxLines, int height) {
        for (int size = largest; ; size -= step) {
            Font font = tracked(face, size, size > 24 ? -0.02 : 0);
            int leading = Math.round(size * 1.12f);
            List<String> lines = wrap(g, text, font, width);
            boolean last = size - step < smallest;
            int allowed = Math.max(1, Math.min(maxLines, height / leading));
            if (lines.size() <= allowed) return new Fitted(font, lines, leading);
            if (last) {
                List<String> kept = new ArrayList<>(lines.subList(0, allowed));
                String end = kept.get(allowed - 1);
                while (!end.isEmpty() && g.getFontMetrics(font).stringWidth(end + "…") > width) end = end.substring(0, end.length() - 1);
                kept.set(allowed - 1, end.stripTrailing() + "…");
                return new Fitted(font, kept, leading);
            }
        }
    }

    private static List<String> wrap(Graphics2D g, String text, Font font, int width) {
        var metrics = g.getFontMetrics(font);
        List<String> lines = new ArrayList<>();
        String line = "";
        // French sets these signs apart by a space that must not end a line.
        for (String word : text.strip().replaceAll("\\s+([:;!?»])", "\u00a0$1").replaceAll("«\\s+", "«\u00a0").split("\\s+")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            if (metrics.stringWidth(longer) <= width) {
                line = longer;
                continue;
            }
            if (!line.isEmpty()) lines.add(line);
            // A word wider than the line is broken: nothing may run over the book.
            while (metrics.stringWidth(word) > width) {
                int cut = word.length() - 1;
                while (cut > 1 && metrics.stringWidth(word.substring(0, cut)) > width) cut--;
                lines.add(word.substring(0, cut));
                word = word.substring(cut);
            }
            line = word;
        }
        if (!line.isEmpty()) lines.add(line);
        return lines;
    }

    private static void lines(Graphics2D g, Fitted text, int x, int baseline) {
        g.setFont(text.font());
        for (int i = 0; i < text.lines().size(); i++) g.drawString(text.lines().get(i), x, baseline + i * text.leading());
    }

    private static void logo(Graphics2D g, double x, double y, double size) {
        double unit = size / 64;
        for (double[] bar : LOGO) {
            g.fill(new RoundRectangle2D.Double(x + bar[0] * unit, y + bar[1] * unit, 3.4 * unit, bar[2] * unit, 3.4 * unit, 3.4 * unit));
        }
    }

    private static boolean light(Color color) {
        return color.getRed() * 0.3 + color.getGreen() * 0.59 + color.getBlue() * 0.11 > 170;
    }

    private static Font spaced(Font face, int size) {
        return tracked(face, size, 0.1);
    }

    private static Font tracked(Font face, int size, double tracking) {
        return face.deriveFont((float) size).deriveFont(Map.of(TextAttribute.TRACKING, tracking, TextAttribute.KERNING, TextAttribute.KERNING_ON));
    }

    private static byte[] jpeg(BufferedImage image) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (var out = ImageIO.createImageOutputStream(bytes)) {
            ImageWriteParam quality = writer.getDefaultWriteParam();
            quality.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            quality.setCompressionQuality(0.9f);
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), quality);
        } catch (IOException impossible) {
            throw new UncheckedIOException(impossible);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    private static Font font(String file) {
        try (InputStream in = BookShareImages.class.getResourceAsStream("/share-image/" + file)) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException | FontFormatException missing) {
            throw new IllegalStateException("Font not readable: " + file, missing);
        }
    }
}
