package com.grioteproject.platform.depot.infra.pdf;

import com.grioteproject.platform.depot.domain.model.PageSheet;
import com.grioteproject.platform.depot.domain.port.PageRenderer;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.NotFoundException;
import com.grioteproject.platform.shared.exception.TooManyRequestsException;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.IOUtils;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Draws pages with PDFBox. The last files read wait in the temporary directory: a reader asks for dozens of
 * pages of one thesis in a row, and storage should be asked for it once.
 */
@Component
class PdfBoxPageRenderer implements PageRenderer {

    private static final Logger log = LoggerFactory.getLogger(PdfBoxPageRenderer.class);

    private static final int WIDTH = 1240;
    private static final int MAX_HEIGHT = 2600;
    private static final int FILES_KEPT = 8;
    /** Drawing takes a processor for a moment: the rest of the API must keep the others. */
    private static final int AT_ONCE = 2;
    private static final int PATIENCE_SECONDS = 20;

    private final Semaphore turns = new Semaphore(AT_ONCE, true);
    private final Map<String, Path> files = new LinkedHashMap<>(16, 0.75f, true);

    private interface Work<T> {
        T on(PDDocument document) throws IOException;
    }

    @Override
    public PageSheet measure(String key, Supplier<InputStream> source) {
        return with(key, source, document -> {
            if (document.getNumberOfPages() == 0) throw new NotFoundException("Ce document n'a aucune page.");
            PDRectangle size = upright(document.getPage(0));
            return new PageSheet(document.getNumberOfPages(), size.getHeight() / size.getWidth());
        });
    }

    @Override
    public byte[] draw(String key, Supplier<InputStream> source, int page, String mark) {
        return with(key, source, document -> {
            if (page < 1 || page > document.getNumberOfPages()) throw new NotFoundException("Page", "numéro", page);
            PDRectangle size = upright(document.getPage(page - 1));
            PDFRenderer renderer = new PDFRenderer(document);
            renderer.setSubsamplingAllowed(true);
            // Whatever size the file declares, the picture stays within bounds.
            float scale = Math.min(WIDTH / size.getWidth(), MAX_HEIGHT / size.getHeight());
            BufferedImage image = renderer.renderImage(page - 1, scale, ImageType.RGB);
            sign(image, mark);
            return jpeg(image);
        });
    }

    private <T> T with(String key, Supplier<InputStream> source, Work<T> work) {
        boolean mine = false;
        try {
            mine = turns.tryAcquire(PATIENCE_SECONDS, TimeUnit.SECONDS);
            if (!mine) throw new TooManyRequestsException("Beaucoup de lecteurs en ce moment : réessayez dans un instant.");
            try (PDDocument document = open(key, source)) {
                return work.on(document);
            }
        } catch (IOException unreadable) {
            log.warn("PDF page not drawn: {}", unreadable.getMessage());
            throw new BadRequestException("Ce document ne peut pas être affiché.");
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            throw new TooManyRequestsException("La lecture a été interrompue : réessayez.");
        } finally {
            if (mine) turns.release();
        }
    }

    /** Opened under the lock: a file pushed out by a newer one is deleted, which an open file survives. */
    private synchronized PDDocument open(String key, Supplier<InputStream> source) throws IOException {
        Path file = files.get(key);
        if (file == null || !Files.exists(file)) {
            file = Files.createTempFile("griote-read-", ".pdf");
            try (InputStream in = source.get()) {
                Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException | RuntimeException failed) {
                Files.deleteIfExists(file);
                throw failed;
            }
            file.toFile().deleteOnExit();
            files.put(key, file);
            if (files.size() > FILES_KEPT) {
                var oldest = files.entrySet().iterator();
                Files.deleteIfExists(oldest.next().getValue());
                oldest.remove();
            }
        }
        return Loader.loadPDF(file.toFile(), "", null, null, IOUtils.createTempFileOnlyStreamCache());
    }

    private static PDRectangle upright(PDPage page) {
        PDRectangle box = page.getCropBox();
        return page.getRotation() % 180 == 0 ? box : new PDRectangle(box.getHeight(), box.getWidth());
    }

    /** The reader's name across the whole page, part of the picture itself: cropping or retouching one line does not remove it. */
    private static void sign(BufferedImage image, String mark) {
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 25));
            g.setColor(new Color(90, 90, 100, 38));
            int step = g.getFontMetrics().stringWidth(mark) + 90;
            int reach = image.getWidth() + image.getHeight();
            g.rotate(Math.toRadians(-28));
            for (int y = 0, row = 0; y < reach * 2; y += 190, row++) {
                for (int x = -reach - (row % 2) * step / 2; x < reach; x += step) g.drawString(mark, x, y);
            }
        } finally {
            g.dispose();
        }
    }

    private static byte[] jpeg(BufferedImage image) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (var out = ImageIO.createImageOutputStream(bytes)) {
            ImageWriteParam quality = writer.getDefaultWriteParam();
            quality.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            quality.setCompressionQuality(0.8f);
            writer.setOutput(out);
            writer.write(null, new IIOImage(image, null, null), quality);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
