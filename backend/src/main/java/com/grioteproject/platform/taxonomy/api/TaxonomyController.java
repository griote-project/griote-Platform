package com.grioteproject.platform.taxonomy.api;

import com.grioteproject.platform.taxonomy.api.dto.CategoryRequest;
import com.grioteproject.platform.taxonomy.api.dto.CategoryResponse;
import com.grioteproject.platform.taxonomy.api.dto.OkResponse;
import com.grioteproject.platform.taxonomy.api.dto.TagRequest;
import com.grioteproject.platform.taxonomy.api.dto.TagResponse;
import com.grioteproject.platform.taxonomy.application.TaxonomyService;

import com.grioteproject.platform.shared.security.CurrentAccount;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Reading is public; every write is the back office's, except that a signed-in member may propose an addition. */
@RestController
public class TaxonomyController {

    private final TaxonomyService taxonomy;

    TaxonomyController(TaxonomyService taxonomy) {
        this.taxonomy = taxonomy;
    }

    @GetMapping("/api/categories")
    public List<CategoryResponse> categories() {
        return taxonomy.listCategories().stream().map(CategoryResponse::of).toList();
    }

    @PostMapping("/api/categories")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest request) {
        return CategoryResponse.of(taxonomy.createCategory(request.toChanges()));
    }

    @PostMapping("/api/categories/proposals")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse proposeCategory(@Valid @RequestBody TagRequest request, Authentication authentication) {
        return CategoryResponse.of(taxonomy.proposeCategory(CurrentAccount.id(authentication), request.name()));
    }

    @PatchMapping("/api/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryResponse updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest request) {
        return CategoryResponse.of(taxonomy.updateCategory(id, request.toChanges()));
    }

    @DeleteMapping("/api/categories/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public OkResponse deleteCategory(@PathVariable Long id) {
        taxonomy.deleteCategory(id);
        return new OkResponse(true);
    }

    @GetMapping("/api/tags")
    public List<TagResponse> tags() {
        return taxonomy.listTags().stream().map(TagResponse::of).toList();
    }

    @PostMapping("/api/tags")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public TagResponse createTag(@Valid @RequestBody TagRequest request) {
        return TagResponse.of(taxonomy.createTag(request.name()));
    }

    @PostMapping("/api/tags/proposals")
    @ResponseStatus(HttpStatus.CREATED)
    public TagResponse proposeTag(@Valid @RequestBody TagRequest request, Authentication authentication) {
        return TagResponse.of(taxonomy.proposeTag(CurrentAccount.id(authentication), request.name()));
    }

    @PatchMapping("/api/tags/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TagResponse renameTag(@PathVariable Long id, @Valid @RequestBody TagRequest request) {
        return TagResponse.of(taxonomy.renameTag(id, request.name()));
    }

    @DeleteMapping("/api/tags/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public OkResponse deleteTag(@PathVariable Long id) {
        taxonomy.deleteTag(id);
        return new OkResponse(true);
    }
}
