package io.github.salyvn.omnipet.paper.config;

/**
 * Configuration for asynchronous Modrinth and SpigotMC update checks.
 */
public record UpdateCheckerConfig(
        boolean enabled,
        String modrinthProjectId,
        int spigotResourceId) {
    public static final String DEFAULT_MODRINTH_PROJECT_ID = "omnipet";

    public UpdateCheckerConfig {
        modrinthProjectId = modrinthProjectId == null ? "" : modrinthProjectId.trim();
        if (spigotResourceId < 0) {
            throw new IllegalArgumentException("update-checker.spigot-resource-id must be >= 0");
        }
    }

    public static UpdateCheckerConfig defaults() {
        return new UpdateCheckerConfig(true, DEFAULT_MODRINTH_PROJECT_ID, 0);
    }
}
