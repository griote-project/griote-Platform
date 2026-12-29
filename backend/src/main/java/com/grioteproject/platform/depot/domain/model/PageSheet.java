package com.grioteproject.platform.depot.domain.model;

/** What a reader needs to lay out a document before its pages arrive; {@code ratio} is the height over the width of the first. */
public record PageSheet(int count, double ratio) {
}
