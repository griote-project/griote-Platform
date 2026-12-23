package com.grioteproject.platform.storage.domain;

/** A file sent with a form, read out of the HTTP request so no use case depends on servlet types. */
public record Upload(String originalName, String contentType, byte[] content) {

    public boolean isEmpty() {
        return content == null || content.length == 0;
    }

    /**
     * The same file with the type its content proves. A phone or a browser often sends a PDF as
     * {@code application/octet-stream}, {@code application/x-pdf} or with no type at all: it is still a PDF.
     */
    public Upload withDetectedType() {
        boolean pdf = content != null && content.length >= 5 && content[0] == '%' && content[1] == 'P' && content[2] == 'D'
                && content[3] == 'F' && content[4] == '-';
        return pdf && !"application/pdf".equalsIgnoreCase(contentType) ? new Upload(originalName, "application/pdf", content) : this;
    }
}
