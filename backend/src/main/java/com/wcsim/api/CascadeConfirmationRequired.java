package com.wcsim.api;

import java.util.List;

public class CascadeConfirmationRequired extends RuntimeException {
    public final List<Long> affectedMatchIds;
    public CascadeConfirmationRequired(List<Long> affectedMatchIds) {
        super("Cascade confirmation required");
        this.affectedMatchIds = affectedMatchIds;
    }
}
