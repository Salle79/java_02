package com.example.acl.engine;

import com.example.acl.model.AclRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Tests that map out the internal lookup path of {@link CustomAclEngine}.
 * These tests use reflection to inspect the engine's internal data structures
 * and print the keys and lists consulted during a lookup.
 */
public class CustomAclEngineTraceTests {

    private CustomAclEngine engine;

    @BeforeEach
    public void setup() throws Exception {
        engine = new CustomAclEngine();
        String json = new String(Files.readAllBytes(Paths.get("schedule-acl.json")));
        engine.loadModuleFromJson(json);
    }

    @Test
    public void traceRestLookupScheduleJobsGet() throws Exception {
        // Access the restExactRules and restPatternRules maps via reflection
        Field restExactField = CustomAclEngine.class.getDeclaredField("restExactRules");
        restExactField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, Map<String, List<AclRule>>> restExact =
                (Map<String, Map<String, List<AclRule>>>) restExactField.get(engine);

        Field restPatternField = CustomAclEngine.class.getDeclaredField("restPatternRules");
        restPatternField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, List<?>> restPatterns =
                (Map<String, List<?>>) restPatternField.get(engine);

        // For GET method, show the exact basePath keys and entries
        Map<String, List<AclRule>> getRules = restExact.get("GET");
        System.out.println("GET exact basePath keys: " + getRules.keySet());
        assertNotNull(getRules.get("schedule/jobs"));
        System.out.println("schedule/jobs rules: " + getRules.get("schedule/jobs"));

        // Show how many pattern rules exist for GET (e.g. schedule/configs/\\d+/ready)
        System.out.println("GET pattern count: " +
                (restPatterns.get("GET") != null ? restPatterns.get("GET").size() : 0));

        // Finally, perform the lookup and assert it succeeds
        Set<String> perms = Set.of("se.cambio.platform.scheduler.schedule:Read");
        boolean canGet = engine.canAccessRest("GET", "schedule/jobs", perms);
        assertEquals(true, canGet);
    }

    @Test
    public void traceMethodLookupSchemeManagerWildcard() throws Exception {
        // Access the methodRules map via reflection
        Field methodField = CustomAclEngine.class.getDeclaredField("methodRules");
        methodField.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, List<?>> methodRules =
                (Map<String, List<?>>) methodField.get(engine);

        String resourceKey = "se.cambiosys.spider.SchemeModule.remote.SchemeManagerEjb";
        System.out.println("Method rules keys: " + methodRules.keySet());
        System.out.println("SchemeManagerEjb patterns count: " + methodRules.get(resourceKey).size());

        // Check that the wildcard pattern "*.*" actually grants access
        Set<String> perms = Set.of("se.cambiosys.client.resourceplanningmodule.Schedule:Book");
        boolean allowed = engine.canAccessMethod(resourceKey, "anyMethod", perms);
        assertEquals(true, allowed);
    }
}
