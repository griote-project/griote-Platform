package com.grioteproject.platform.depot.api.dto;

import jakarta.validation.constraints.NotNull;

public record DownloadableRequest(@NotNull(message = "Indiquez si le téléchargement est autorisé.") Boolean downloadable) {
}
