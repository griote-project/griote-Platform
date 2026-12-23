package com.grioteproject.platform.storage.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class UploadTest {

    private static byte[] pdf() {
        return "%PDF-1.7\n1 0 obj".getBytes(StandardCharsets.US_ASCII);
    }

    @Test
    @DisplayName("a PDF is a PDF whatever type a phone or a browser declared, or none at all")
    void aPdfIsRecognisedByItsContent() {
        for (String declared : new String[]{"application/octet-stream", "application/x-pdf", "binary/octet-stream", "", null}) {
            assertThat(new Upload("memoire.pdf", declared, pdf()).withDetectedType().contentType()).isEqualTo("application/pdf");
        }
    }

    @Test
    @DisplayName("a file that is not a PDF keeps the type it declared, and a declared PDF is left as it is")
    void otherFilesAreUntouched() {
        Upload exe = new Upload("a.exe", "application/octet-stream", new byte[]{'M', 'Z', 1, 2, 3, 4});
        assertThat(exe.withDetectedType()).isSameAs(exe);
        Upload png = new Upload("a.png", "image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G'});
        assertThat(png.withDetectedType()).isSameAs(png);
        Upload declared = new Upload("a.pdf", "application/pdf", pdf());
        assertThat(declared.withDetectedType()).isSameAs(declared);
        assertThat(new Upload("empty.pdf", null, new byte[0]).withDetectedType().contentType()).isNull();
    }
}
