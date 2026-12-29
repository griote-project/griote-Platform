package com.grioteproject.platform.depot.api.dto;

import com.grioteproject.platform.depot.domain.model.PageSheet;

public record PagesResponse(int count, double ratio) {

    public static PagesResponse of(PageSheet sheet) {
        return new PagesResponse(sheet.count(), sheet.ratio());
    }
}
