package org.pceinrichter.model;

import java.util.List;

/** Root object of config.json. */
public record AppConfig(List<AppEntry> apps) {}
