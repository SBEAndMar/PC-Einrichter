package org.pceinrichter.model;

import java.util.List;

/** One installable app, as described in config.json. */
public record AppEntry(
        String name,
        String wingetId,
        List<String> extraArgs   // optional, can be null
) {}