package com.grioteproject.platform.depot.infra.pdf;

import com.grioteproject.platform.depot.domain.model.PageSheet;
import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.shared.exception.NotFoundException;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class PdfBoxPageRendererTest {

    private final PdfBoxPageRenderer renderer = new PdfBoxPageRenderer();
    private final AtomicInteger reads = new AtomicInteger();

    private Supplier<InputStream> pdf(PDRectangle... pages) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            for (PDRectangle size : pages) document.addPage(new PDPage(size));
            document.save(bytes);
        }
        return () -> {
            reads.incrementAndGet();
            return new ByteArrayInputStream(bytes.toByteArray());
        };
    }

    @Test
    @DisplayName("a page is a picture marked with the reader's name, and the file is fetched once")
    void drawsAMarkedPage() throws Exception {
        Supplier<InputStream> source = pdf(PDRectangle.A4, PDRectangle.A4);

        PageSheet sheet = renderer.measure("k", source);
        BufferedImage page = ImageIO.read(new ByteArrayInputStream(renderer.draw("k", source, 2, "Awa Diop · membre 3")));

        assertThat(sheet.count()).isEqualTo(2);
        assertThat(sheet.ratio()).isCloseTo(1.414, within(0.01));
        assertThat(page.getWidth()).isBetween(1238, 1242);
        long marked = 0;
        for (int x = 0; x < page.getWidth(); x += 3) for (int y = 0; y < page.getHeight(); y += 3) if ((page.getRGB(x, y) & 0xff) < 240) marked++;
        assertThat(marked).as("an empty page carries only the mark").isGreaterThan(500);
        assertThat(reads).hasValue(1);
    }

    @Test
    @DisplayName("a page that declares a giant size does not give a giant picture")
    void boundsTheSize() throws Exception {
        BufferedImage page = ImageIO.read(new ByteArrayInputStream(renderer.draw("tall", pdf(new PDRectangle(100, 14_000)), 1, "x")));

        assertThat(page.getHeight()).isLessThanOrEqualTo(2601);
    }

    @Test
    @DisplayName("a page out of range is not found, and a file that is no PDF is refused")
    void refuses() throws Exception {
        Supplier<InputStream> source = pdf(PDRectangle.A4);

        assertThatThrownBy(() -> renderer.draw("one", source, 2, "x")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> renderer.draw("one", source, 0, "x")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> renderer.measure("bad", () -> new ByteArrayInputStream(new byte[]{1, 2, 3}))).isInstanceOf(BadRequestException.class);
    }
}
