package com.grioteproject.platform.depot.api;

import com.grioteproject.platform.depot.api.dto.ChecklistRequest;
import com.grioteproject.platform.depot.api.dto.DepotDetailsRequest;
import com.grioteproject.platform.depot.api.dto.DepotResponse;
import com.grioteproject.platform.depot.api.dto.DocumentResponse;
import com.grioteproject.platform.depot.api.dto.DownloadTicketResponse;
import com.grioteproject.platform.depot.api.dto.DownloadableRequest;
import com.grioteproject.platform.depot.api.dto.ReadinessResponse;
import com.grioteproject.platform.depot.api.dto.SubmissionRequest;
import com.grioteproject.platform.depot.application.DepotChanges;
import com.grioteproject.platform.depot.application.DepotDocumentService;
import com.grioteproject.platform.depot.application.DepotDraft;
import com.grioteproject.platform.depot.application.DepotFilter;
import com.grioteproject.platform.depot.application.DepotReviewService;
import com.grioteproject.platform.depot.application.DepotService;
import com.grioteproject.platform.depot.application.ReviewChecklist;
import com.grioteproject.platform.depot.application.DocumentDownload;
import com.grioteproject.platform.depot.application.DocumentList;
import com.grioteproject.platform.depot.domain.model.AcademicLevel;
import com.grioteproject.platform.depot.domain.model.DepotKind;
import com.grioteproject.platform.depot.domain.model.DepotDocument;
import com.grioteproject.platform.shared.dto.MessageResponse;
import com.grioteproject.platform.shared.dto.ReasonRequest;
import com.grioteproject.platform.shared.publication.Viewer;
import com.grioteproject.platform.shared.security.CurrentAccount;
import com.grioteproject.platform.shared.web.FormFields;
import com.grioteproject.platform.storage.api.Uploads;
import com.grioteproject.platform.storage.domain.Upload;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/depots")
public class DepotController {

    private final DepotService depots;
    private final DepotReviewService reviews;
    private final DepotDocumentService documents;

    DepotController(DepotService depots, DepotReviewService reviews, DepotDocumentService documents) {
        this.depots = depots;
        this.reviews = reviews;
        this.documents = documents;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DepotResponse create(@RequestParam(required = false) String title,
                                @RequestParam(required = false) String description,
                                @RequestParam(name = "category_id", required = false) String categoryId,
                                @RequestParam(name = "tag_ids", required = false) String tagIds,
                                @RequestParam(required = false) String status,
                                @RequestParam(required = false) String kind,
                                @RequestParam(name = "supervisor_email", required = false) String supervisorEmail,
                                @ModelAttribute DepotDetailsRequest details,
                                @RequestPart(name = "preview_image", required = false) MultipartFile previewImage,
                                @RequestPart(name = "documents", required = false) List<MultipartFile> files,
                                Authentication authentication) {
        DepotDraft draft = new DepotDraft(title, description, FormFields.id(categoryId, "category_id"),
                FormFields.ids(tagIds), details.toDetails(), FormFields.status(status),
                FormFields.choice(kind, DepotKind.class, "kind"), supervisorEmail);
        return DepotResponse.of(depots.create(CurrentAccount.id(authentication), draft, Uploads.of(previewImage), uploads(files)),
                CurrentAccount.viewer(authentication));
    }

    @GetMapping
    public List<DepotResponse> list(@RequestParam(required = false) String status,
                                    @RequestParam(name = "owner_id", required = false) String ownerId,
                                    @RequestParam(name = "category_id", required = false) String categoryId,
                                    @RequestParam(required = false) String level,
                                    @RequestParam(required = false) String kind,
                                    Authentication authentication) {
        Viewer viewer = CurrentAccount.viewer(authentication);
        Long owner = "me".equals(ownerId) ? viewer.accountId() : FormFields.id(ownerId, "owner_id");
        DepotFilter filter = new DepotFilter(FormFields.status(status), owner, FormFields.id(categoryId, "category_id"),
                FormFields.choice(level, AcademicLevel.class, "level"), FormFields.choice(kind, DepotKind.class, "kind"));
        return depots.list(viewer, filter).stream().map(DepotResponse::of).toList();
    }

    /** By the words of its address, or by its id: links shared before addresses had words keep working. */
    @GetMapping("/{ref}")
    public DepotResponse get(@PathVariable String ref, Authentication authentication) {
        Viewer viewer = CurrentAccount.viewer(authentication);
        boolean id = ref.matches("[0-9]{1,18}");
        return DepotResponse.of(id ? depots.read(viewer, Long.valueOf(ref)) : depots.readBySlug(viewer, ref), viewer);
    }

    @PatchMapping("/{id}/downloadable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void allowDownloads(@PathVariable Long id, @Valid @RequestBody DownloadableRequest choice, Authentication authentication) {
        documents.allowDownloads(CurrentAccount.viewer(authentication), id, choice.downloadable());
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DepotResponse update(@PathVariable Long id,
                                @RequestParam(required = false) String title,
                                @RequestParam(required = false) String description,
                                @RequestParam(name = "category_id", required = false) String categoryId,
                                @RequestParam(name = "tag_ids", required = false) String tagIds,
                                @RequestParam(name = "supervisor_email", required = false) String supervisorEmail,
                                @ModelAttribute DepotDetailsRequest details,
                                @RequestPart(name = "preview_image", required = false) MultipartFile previewImage,
                                @RequestPart(name = "documents", required = false) List<MultipartFile> files,
                                Authentication authentication) {
        DepotChanges changes = new DepotChanges(title, description, FormFields.id(categoryId, "category_id"),
                FormFields.ids(tagIds), details.toDetails(), supervisorEmail);
        Viewer viewer = CurrentAccount.viewer(authentication);
        return DepotResponse.of(depots.update(viewer, id, changes, Uploads.of(previewImage), uploads(files)), viewer);
    }

    @DeleteMapping("/{id}")
    public MessageResponse delete(@PathVariable Long id, Authentication authentication) {
        depots.delete(CurrentAccount.viewer(authentication), id);
        return new MessageResponse("Dépôt supprimé avec succès.");
    }

    @GetMapping("/{id}/readiness")
    public ReadinessResponse readiness(@PathVariable Long id, Authentication authentication) {
        List<String> missing = reviews.listMissingForReview(CurrentAccount.viewer(authentication), id);
        return new ReadinessResponse(missing.isEmpty(), missing);
    }

    @PatchMapping("/{id}/submit")
    public DepotResponse submit(@PathVariable Long id, @RequestBody(required = false) SubmissionRequest declaration,
                                Authentication authentication) {
        return DepotResponse.of(reviews.submit(CurrentAccount.id(authentication), id,
                declaration != null && declaration.rightsConfirmed()), CurrentAccount.viewer(authentication));
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public DepotResponse approve(@PathVariable Long id, @RequestBody(required = false) ChecklistRequest checks,
                                 Authentication authentication) {
        return DepotResponse.of(reviews.approve(CurrentAccount.id(authentication), id,
                checks == null ? ReviewChecklist.none() : checks.toChecklist()));
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public DepotResponse reject(@PathVariable Long id, @RequestBody(required = false) ReasonRequest request,
                                Authentication authentication) {
        return DepotResponse.of(reviews.reject(CurrentAccount.id(authentication), id, request == null ? null : request.reason()));
    }

    @PatchMapping("/{id}/request-changes")
    @PreAuthorize("hasRole('ADMIN')")
    public DepotResponse requestChanges(@PathVariable Long id, @RequestBody(required = false) ReasonRequest request,
                                        Authentication authentication) {
        return DepotResponse.of(reviews.requestChanges(CurrentAccount.id(authentication), id,
                request == null ? null : request.reason()));
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public DepotResponse archive(@PathVariable Long id) {
        return DepotResponse.of(reviews.archive(id));
    }

    @PatchMapping("/{id}/unarchive")
    @PreAuthorize("hasRole('ADMIN')")
    public DepotResponse unarchive(@PathVariable Long id) {
        return DepotResponse.of(reviews.unarchive(id));
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse addDocument(@PathVariable Long id,
                                        @RequestPart(name = "document", required = false) MultipartFile document,
                                        Authentication authentication) {
        DepotDocument saved = documents.add(CurrentAccount.viewer(authentication), id, Uploads.of(document));
        return DocumentResponse.of(saved);
    }

    @GetMapping("/{id}/documents")
    public List<DocumentResponse> listDocuments(@PathVariable Long id, Authentication authentication) {
        DocumentList found = documents.list(CurrentAccount.viewer(authentication), id);
        return found.documents().stream().map(document -> DocumentResponse.of(document)).toList();
    }

    @DeleteMapping("/{id}/documents/{documentId}")
    public MessageResponse removeDocument(@PathVariable Long id, @PathVariable Long documentId, Authentication authentication) {
        documents.remove(CurrentAccount.viewer(authentication), id, documentId);
        return new MessageResponse("Document supprimé avec succès.");
    }

    /** What the reader of the page shows, for signed-in members: not counted as a download. */
    @GetMapping("/{id}/documents/{documentId}/content")
    public void content(@PathVariable Long id, @PathVariable Long documentId, Authentication authentication,
                        HttpServletResponse response) throws IOException {
        send(documents.open(CurrentAccount.viewer(authentication), id, documentId), response);
    }

    /** The full text is for signed-in members. */
    @GetMapping("/{id}/documents/{documentId}/download")
    public void download(@PathVariable Long id, @PathVariable Long documentId, Authentication authentication,
                         HttpServletResponse response) throws IOException {
        send(documents.download(CurrentAccount.viewer(authentication), id, documentId), response);
    }

    /** What the page puts in the link below: the browser then saves the file itself, whatever its size. */
    @PostMapping("/{id}/documents/{documentId}/download-ticket")
    public DownloadTicketResponse downloadTicket(@PathVariable Long id, @PathVariable Long documentId, Authentication authentication) {
        return new DownloadTicketResponse(documents.issueTicket(CurrentAccount.viewer(authentication), id, documentId));
    }

    /** Open to a request without an access token: the ticket says who is downloading. */
    @GetMapping("/{id}/documents/{documentId}/file")
    public void file(@PathVariable Long id, @PathVariable Long documentId, @RequestParam(required = false) String ticket,
                     HttpServletResponse response) throws IOException {
        send(documents.downloadWith(ticket, id, documentId), response);
    }

    private static void send(DocumentDownload file, HttpServletResponse response) throws IOException {
        response.setContentType(file.contentType() != null ? file.contentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setContentLengthLong(file.size());
        // Member-only content must not sit in a shared cache, and a browser must not guess a type for it.
        response.setHeader(HttpHeaders.CACHE_CONTROL, "private");
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(file.filename(), StandardCharsets.UTF_8).build().toString());
        try (InputStream in = file.content(); var out = response.getOutputStream()) {
            in.transferTo(out);
        }
    }

    private static List<Upload> uploads(List<MultipartFile> files) {
        if (files == null) return List.of();
        return files.stream().map(Uploads::of).filter(Objects::nonNull).toList();
    }
}
