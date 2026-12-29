package com.grioteproject.platform.depot.application;

import com.grioteproject.platform.depot.domain.model.PageSheet;
import com.grioteproject.platform.shared.publication.Viewer;

/**
 * Reading a published document without ever receiving its file: page after page, as pictures that carry the
 * reader's name. It is how a work whose author forbids downloads is read.
 */
public interface DepotPages {

    PageSheet describe(Viewer viewer, Long depotId, Long documentId);

    /** One page, from 1, as a JPEG. */
    byte[] draw(Viewer viewer, Long depotId, Long documentId, int page);
}
