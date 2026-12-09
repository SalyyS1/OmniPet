package io.github.salyvn.omnipet.paper.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Copies bundled starter pet and egg definitions into empty data directories on first startup.
 */
public final class StarterCatalogSeeder {
    public static final List<String> STARTER_PETS = List.of(
            "ember_fox",
            "frost_owl",
            "moss_golem");

    public static final List<String> STARTER_EGGS = List.of(
            "ember_fox_egg",
            "frost_owl_egg",
            "moss_golem_egg",
            "starter_companion_egg");

    private StarterCatalogSeeder() {}

    public static SeedResult seedIfEmpty(Path dataRoot, Consumer<String> infoSink) throws IOException {
        Objects.requireNonNull(dataRoot, "data root");
        Objects.requireNonNull(infoSink, "info sink");
        int petsWritten = seedDirectory(dataRoot.resolve("pets"), "starter/pets/", STARTER_PETS);
        int eggsWritten = seedDirectory(dataRoot.resolve("eggs"), "starter/eggs/", STARTER_EGGS);
        if (petsWritten > 0 || eggsWritten > 0) {
            infoSink.accept("Seeded " + petsWritten + " starter pet definitions and "
                    + eggsWritten + " starter egg definitions.");
        }
        return new SeedResult(petsWritten, eggsWritten);
    }

    private static int seedDirectory(Path directory, String resourcePrefix, List<String> ids) throws IOException {
        if (Files.exists(directory, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.isSymbolicLink(directory) || !Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Starter catalog directory is not a regular directory: " + directory);
            }
            if (hasYamlFiles(directory)) {
                return 0;
            }
        } else {
            Files.createDirectories(directory);
        }

        int written = 0;
        for (String id : ids) {
            String resourcePath = resourcePrefix + id + ".yml";
            String content = readResource(resourcePath);
            if (content == null) continue;
            Path target = directory.resolve(id + ".yml");
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) continue;
            Files.writeString(target, content, StandardCharsets.UTF_8);
            written++;
        }
        return written;
    }

    private static boolean hasYamlFiles(Path directory) throws IOException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory, "*.yml")) {
            return stream.iterator().hasNext();
        }
    }

    static String readResource(String resourcePath) throws IOException {
        try (InputStream input = StarterCatalogSeeder.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (input == null) return null;
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public record SeedResult(int petsWritten, int eggsWritten) {}
}
