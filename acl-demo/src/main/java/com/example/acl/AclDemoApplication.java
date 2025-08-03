package com.example.acl;


import com.example.acl.engine.CustomAclEngine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;

public class AclDemoApplication {
    public static void main(String[] args) throws IOException, InterruptedException {
        String json = new String(Files.readAllBytes(Paths.get("mini-acl.json")));
        CustomAclEngine engine = new CustomAclEngine();
        engine.loadModuleFromJson(json);

        Set<String> perms = Set.of("se.cambio.platform.scheduler.schedule:Read");

        // Simulate 1 million lookups (adjust if you need more or fewer)
        for (int i = 0; i < 1_000_000; i++) {
            engine.canAccessRest("GET", "api/items/real/123", perms);
          // engine.canAccessRest("GET", "schedule/jobs", perms);
          // engine.canAccessRest("GET", "schedule/configs/123/ready", perms);
          // engine.canAccessRest("POST", "schedule/jobs", perms);
          // engine.canAccessRest("DELETE", "schedule/jobs/99", perms);
          // engine.canAccessMethod(
          //         "se.cambiosys.spider.ScheduleModule.remote.ScheduleManagerEjb",
          //         "book", perms);
        }

        System.out.println("DONE");
        Thread.sleep(3000); // Let you attach with the profiler if needed
    }
}