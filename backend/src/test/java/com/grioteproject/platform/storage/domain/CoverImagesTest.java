package com.grioteproject.platform.storage.domain;

import com.grioteproject.platform.shared.exception.BadRequestException;
import com.grioteproject.platform.support.InMemoryStorage;
import com.grioteproject.platform.support.Pictures;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CoverImagesTest {

    private final InMemoryStorage storage = new InMemoryStorage();

    @Test
    @DisplayName("a script dressed as a picture is refused, whatever type and name it announces")
    void refusesWhatIsNotAPicture() {
        byte[] svg = "<svg xmlns='http://www.w3.org/2000/svg' onload='alert(1)'/>".getBytes();

        assertThatThrownBy(() -> CoverImages.resolve(storage, new Upload("cover.svg", "image/svg+xml", svg), null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("JPG");
        assertThatThrownBy(() -> CoverImages.resolve(storage, new Upload("cover.png", "image/png", svg), null, null))
                .isInstanceOf(BadRequestException.class);
        assertThat(storage.count()).isZero();
    }

    @Test
    @DisplayName("a picture is stored under the type and the extension its bytes show, not the ones announced")
    void storesWhatTheBytesShow() {
        String cover = CoverImages.resolve(storage, new Upload("holiday.html", "text/html", Pictures.webp()), null, null);

        assertThat(cover).startsWith("/api/files/");
        assertThat(storage.lastType()).isEqualTo("image/webp");
        assertThat(storage.lastName()).endsWith(".webp");
    }

    @Test
    @DisplayName("a picture over five megabytes is refused")
    void refusesTheHeavy() {
        byte[] heavy = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(Pictures.png(0), 0, heavy, 0, 9);

        assertThatThrownBy(() -> CoverImages.resolve(storage, new Upload("big.png", "image/png", heavy), null, null))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("5 Mo");
    }

    @Test
    @DisplayName("without an upload, the address given wins over the current cover")
    void addressBeforeCurrent() {
        assertThat(CoverImages.resolve(storage, null, " https://example.org/a.png ", "/api/files/old")).isEqualTo("https://example.org/a.png");
        assertThat(CoverImages.resolve(storage, null, null, "/api/files/old")).isEqualTo("/api/files/old");
    }
}
