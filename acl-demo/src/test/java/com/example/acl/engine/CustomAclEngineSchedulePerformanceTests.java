package com.example.acl.engine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Performance test for the enlarged schedule-acl.json file.
 */
public class CustomAclEngineSchedulePerformanceTests {

    private CustomAclEngine engine;
    private Set<String> userPerms;

    @BeforeEach
    public void setup() throws Exception {
        engine = new CustomAclEngine();
        // Load the enlarged JSON with many dummy entries
        String json = new String(Files.readAllBytes(Paths.get("schedule-acl.json")));
        engine.loadModuleFromJson(json);

        // Add the Book permission used by the real schedule rules
        userPerms = new HashSet<>();
        userPerms.add("se.cambiosys.client.resourceplanningmodule.Schedule:Book");
    }

    @Test
    public void testSchemeManagerWorstCaseLookup() {
        String resourceKey = "se.cambiosys.spider.SchemeModule.remote.SchemeManagerEjb";
        String action = "anyMethod"; // matches the "*.*" pattern
        // Warm up
        engine.canAccessMethod(resourceKey, action, userPerms);
        long start1 = System.nanoTime();
        for (int i = 0; i < 10_000; i++) {
            engine.canAccessMethod(resourceKey, action, userPerms);
        }
        long elapsed1 = System.nanoTime() - start1;

        // Even with thousands of dummy entries, lookup time should remain roughly constant
        // You can adjust the factor depending on your machine's variability
        assertTrue(elapsed1 < 20_000_000, // for example: < 20 ms total
                "Lookup took too long: " + elapsed1 + " ns");
    }
}
