package com.grioteproject.platform.seo.infra.image;

import com.grioteproject.platform.seo.domain.model.SeoKind;
import com.grioteproject.platform.seo.domain.model.SeoPage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BookShareImagesTest {

    private final BookShareImages images = new BookShareImages();

    @ParameterizedTest
    @ValueSource(strings = {
            "IA",
            "Détection d'intrusions par apprentissage automatique dans les réseaux universitaires",
            "MISE EN PLACE D’UNE APPLICATION POUR LE SUIVI DU PARCOURS ADMINISTRATIF ETUDIANT DANS LES GRANDES ECOLES CAMEROUNAISES : PROTOTYPE APPLIQUE À L’ENSET DE DOUALA",
            "Anticonstitutionnellementanticonstitutionnellementanticonstitutionnellement et un très long titre qui continue encore, encore et encore, "
                    + "jusqu'à la limite de deux cent cinquante-cinq caractères que la plateforme accepte pour le titre d'un travail de recherche"})
    @DisplayName("any title gives a 1200 by 630 JPEG light enough for messaging apps")
    void draws(String title) throws Exception {
        SeoPage page = new SeoPage(SeoKind.DEPOT, 5L, title, "", null, null, null, "Awa Ndiaye Diop", "Réseaux", List.of(),
                "École Normale Supérieure d'Enseignement Technique de Douala", false, "s", 2026);

        byte[] jpeg = images.draw(page);

        var read = ImageIO.read(new ByteArrayInputStream(jpeg));
        assertThat(read.getWidth()).isEqualTo(1200);
        assertThat(read.getHeight()).isEqualTo(630);
        assertThat(jpeg.length).isLessThan(300_000);
        Files.write(Path.of("target", "share-" + title.length() + ".jpg"), jpeg);
    }
}
