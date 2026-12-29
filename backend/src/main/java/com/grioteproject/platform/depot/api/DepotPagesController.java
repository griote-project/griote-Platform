package com.grioteproject.platform.depot.api;

import com.grioteproject.platform.depot.api.dto.PagesResponse;
import com.grioteproject.platform.depot.application.DepotPages;
import com.grioteproject.platform.shared.security.CurrentAccount;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Reading a published document page by page, for signed-in members. */
@RestController
@RequestMapping("/api/depots/{id}/documents/{documentId}/pages")
class DepotPagesController {

    private final DepotPages pages;

    DepotPagesController(DepotPages pages) {
        this.pages = pages;
    }

    @GetMapping
    PagesResponse describe(@PathVariable Long id, @PathVariable Long documentId, Authentication authentication) {
        return PagesResponse.of(pages.describe(CurrentAccount.viewer(authentication), id, documentId));
    }

    /** Never kept by a browser or a cache: the picture carries the name of the reader who asked for it. */
    @GetMapping(value = "/{page}", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> draw(@PathVariable Long id, @PathVariable Long documentId, @PathVariable int page,
                                Authentication authentication) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(pages.draw(CurrentAccount.viewer(authentication), id, documentId, page));
    }
}
