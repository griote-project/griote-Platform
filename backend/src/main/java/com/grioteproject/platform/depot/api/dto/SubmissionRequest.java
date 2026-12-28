package com.grioteproject.platform.depot.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** The declaration that goes with a submission: rights held, and agreement of the supervisor or other rights holders. */
public record SubmissionRequest(@JsonProperty("rights_confirmed") boolean rightsConfirmed) {
}
