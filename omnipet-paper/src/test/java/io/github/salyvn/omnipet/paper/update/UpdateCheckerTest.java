package io.github.salyvn.omnipet.paper.update;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class UpdateCheckerTest {
    @Test
    void comparesSemanticVersionsReliably() {
        assertTrue(UpdateChecker.isNewer("1.0.1", "1.0.0"));
        assertTrue(UpdateChecker.isNewer("v1.2.0", "1.1.9"));
        assertTrue(UpdateChecker.isNewer("1.0.0", "1.0.0-SNAPSHOT"));
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.0"));
        assertFalse(UpdateChecker.isNewer("1.0.0", "1.0.1"));
        assertFalse(UpdateChecker.isNewer("1.0.0-RC1", "1.0.0"));
    }

    @Test
    void extractsFirstModrinthVersionNumberFromJson() {
        String sample = "[{\"id\":\"abc\",\"version_number\":\"1.2.3\"},{\"version_number\":\"1.0.0\"}]";
        assertEquals(Optional.of("1.2.3"), UpdateChecker.parseFirstModrinthVersion(sample));
        assertEquals(Optional.empty(), UpdateChecker.parseFirstModrinthVersion("[]"));
    }

    @Test
    void evaluatesUpdateAvailabilityState() {
        UpdateChecker.CheckState available = UpdateChecker.evaluate("1.0.0", "1.1.0", "https://modrinth.com/plugin/omnipet");
        assertEquals(UpdateChecker.Status.UPDATE_AVAILABLE, available.status());
        assertEquals("1.1.0", available.latestVersion());

        UpdateChecker.CheckState current = UpdateChecker.evaluate("1.0.0", "1.0.0", "https://modrinth.com/plugin/omnipet");
        assertEquals(UpdateChecker.Status.UP_TO_DATE, current.status());
    }
}
