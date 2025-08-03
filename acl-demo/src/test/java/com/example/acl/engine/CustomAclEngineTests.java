package com.example.acl.engine;

import com.example.acl.model.AclRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link CustomAclEngine} verifying that ACL rules defined in JSON are enforced correctly.
 */
public class CustomAclEngineTests {

    private CustomAclEngine engine;

    @BeforeEach
    public void setUp() throws Exception {
        engine = new CustomAclEngine();
        // Load the sample schedule ACL file from the project root
        String json = new String(Files.readAllBytes(Paths.get("schedule-acl.json")));
        engine.loadModuleFromJson(json);
    }

    @Test
    public void testRestAccessRead() {
        Set<String> perms = new HashSet<>();
        perms.add("se.cambio.platform.scheduler.schedule:Read");
        // GET should be allowed
        assertTrue(engine.canAccessRest("GET", "schedule/jobs", perms));
        // GET on config should be allowed
        assertTrue(engine.canAccessRest("GET", "schedule/configs/123/ready", perms));
        // DELETE should be denied because only Read is present
        assertFalse(engine.canAccessRest("DELETE", "schedule/jobs/123", perms));
        // POST should be denied because only Read is present
        assertFalse(engine.canAccessRest("POST", "schedule/jobs", perms));
    }

    @Test
    public void testRestAccessWrite() {
        Set<String> perms = new HashSet<>();
        perms.add("se.cambio.platform.scheduler.schedule:Write");
        // POST and DELETE require Write
        assertTrue(engine.canAccessRest("POST", "schedule/jobs", perms));
        assertTrue(engine.canAccessRest("DELETE", "schedule/jobs/42", perms));
        // GET requires Read, so should be denied for Write-only user
        assertFalse(engine.canAccessRest("GET", "schedule/jobs", perms));
    }

    @Test
    public void testMethodAccess() {
        Set<String> perms = new HashSet<>();
        perms.add("se.cambiosys.client.resourceplanningmodule.Schedule:Book");
        // All actions on ScheduleManagerEjb requiring Book permission
        assertTrue(engine.canAccessMethod(
                "se.cambiosys.spider.ScheduleModule.remote.ScheduleManagerEjb",
                "book",
                perms));
        assertTrue(engine.canAccessMethod(
                "se.cambiosys.spider.ScheduleModule.remote.ScheduleManagerEjb",
                "modifyTime",
                perms));
        // SchemeManagerEjb with getByIds.* pattern
        assertTrue(engine.canAccessMethod(
                "se.cambiosys.spider.SchemeModule.remote.SchemeManagerEjb",
                "getByIds123",
                perms));
        // SchemeManagerEjb with *.* pattern (should match any method)
        assertTrue(engine.canAccessMethod(
                "se.cambiosys.spider.SchemeModule.remote.SchemeManagerEjb",
                "whatever.anything",
                perms));
        // Should not allow method call without Book permission
        Set<String> noBookPerms = new HashSet<>();
        noBookPerms.add("se.cambio.platform.scheduler.schedule:Read");
        assertFalse(engine.canAccessMethod(
                "se.cambiosys.spider.ScheduleModule.remote.ScheduleManagerEjb",
                "book",
                noBookPerms));
    }

    @Test
    public void testRestLookupScalesSubLinearly() {
        CustomAclEngine engine = new CustomAclEngine();

        // Populate with 10 k dummy REST rules
        for (int i = 0; i < 10_000; i++) {
            AclRule rule = new AclRule();
            rule.setBasePath("path" + i);
            rule.setMethod("GET");
            rule.setAccessPath("path" + i);
            rule.setPermission("Read");
            engine.addRule(rule);
        }

        // Add the target rule
        AclRule target = new AclRule();
        target.setBasePath("target");
        target.setMethod("GET");
        target.setAccessPath("target");
        target.setPermission("Read");
        engine.addRule(target);

        Set<String> userPerms = new HashSet<>();
        userPerms.add("target:Read");

        // Warm up and measure lookup time with 10 k rules
        engine.canAccessRest("GET", "target", userPerms);
        long start1 = System.nanoTime();
        for (int i = 0; i < 10_000; i++) {
            engine.canAccessRest("GET", "target", userPerms);
        }
        long elapsed1 = System.nanoTime() - start1;

        // Add 90 k more dummy rules (total ~100 k)
        for (int i = 10_000; i < 100_000; i++) {
            AclRule rule = new AclRule();
            rule.setBasePath("path" + i);
            rule.setMethod("GET");
            rule.setAccessPath("path" + i);
            rule.setPermission("Read");
            engine.addRule(rule);
        }

        // Warm up again and measure lookup time with 100 k rules
        engine.canAccessRest("GET", "target", userPerms);
        long start2 = System.nanoTime();
        for (int i = 0; i < 10_000; i++) {
            engine.canAccessRest("GET", "target", userPerms);
        }
        long elapsed2 = System.nanoTime() - start2;

        // Expect lookup time to remain roughly constant (e.g. < 5× slower)
        assertTrue(elapsed2 <= elapsed1 * 5,
                "Lookup time grew too quickly: " + elapsed1 + " ns vs " + elapsed2 + " ns");
    }
}
