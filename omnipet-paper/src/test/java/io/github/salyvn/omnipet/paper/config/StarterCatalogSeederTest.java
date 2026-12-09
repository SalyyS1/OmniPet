package io.github.salyvn.omnipet.paper.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.github.salyvn.omnipet.core.domain.incubation.EggDefinition;
import io.github.salyvn.omnipet.core.persistence.FoundationRegistryLoader;
import io.github.salyvn.omnipet.core.persistence.InMemoryRegistrySnapshotRepository;
import io.github.salyvn.omnipet.core.persistence.YamlEggDefinitionRepository;
import io.github.salyvn.omnipet.core.persistence.YamlPetDefinitionRepository;

class StarterCatalogSeederTest {
    @TempDir
    Path dataRoot;

    @Test
    void seedsValidStarterPetsAndEggsOnFirstStartAndDoesNotOverwriteExisting() throws Exception {
        List<String> notes = new ArrayList<>();
        StarterCatalogSeeder.SeedResult first = StarterCatalogSeeder.seedIfEmpty(dataRoot, notes::add);

        assertEquals(StarterCatalogSeeder.STARTER_PETS.size(), first.petsWritten());
        assertEquals(StarterCatalogSeeder.STARTER_EGGS.size(), first.eggsWritten());
        assertFalse(notes.isEmpty());

        YamlPetDefinitionRepository petRepo = new YamlPetDefinitionRepository(dataRoot.resolve("pets"));
        InMemoryRegistrySnapshotRepository registry = new InMemoryRegistrySnapshotRepository();
        var snapshot = new FoundationRegistryLoader().load(petRepo, registry);
        assertEquals(3, snapshot.definitions().size());
        assertTrue(snapshot.definitions().containsKey("ember_fox"));
        assertTrue(snapshot.definitions().containsKey("frost_owl"));
        assertTrue(snapshot.definitions().containsKey("moss_golem"));

        YamlEggDefinitionRepository eggRepo = new YamlEggDefinitionRepository(dataRoot.resolve("eggs"));
        Map<String, EggDefinition> eggs = eggRepo.loadAll();
        assertEquals(4, eggs.size());
        for (EggDefinition egg : eggs.values()) {
            for (var candidate : egg.candidates()) {
                assertTrue(snapshot.definitions().containsKey(candidate.definitionId()),
                        () -> "Egg " + egg.id() + " references missing pet " + candidate.definitionId());
            }
        }

        StarterCatalogSeeder.SeedResult second = StarterCatalogSeeder.seedIfEmpty(dataRoot, ignored -> {});
        assertEquals(0, second.petsWritten());
        assertEquals(0, second.eggsWritten());
    }
}
