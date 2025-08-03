package com.example.acl.model;

import java.util.List;

/**
 * Represents a single ACL rule for either REST or method-based access.
 */
public class AclRule {
    // Common access properties
    private String accessPath;
    private String permission;

    // REST-specific properties
    private String basePath;    // e.g. "schedule/jobs" or regex like "schedule/jobs/.*"
    private String method;      // HTTP method, e.g. GET, POST

    // Method-based properties
    private String resource;    // e.g. "se.cambiosys.spider.DatumService.remote.DatumManagerV2Ejb"
    private List<String> actionPatterns; // e.g. ["get.*", "find.*"]

    public String getAccessPath() {
        return accessPath;
    }
    public void setAccessPath(String accessPath) {
        this.accessPath = accessPath;
    }
    public String getPermission() {
        return permission;
    }
    public void setPermission(String permission) {
        this.permission = permission;
    }
    public String getBasePath() {
        return basePath;
    }
    public void setBasePath(String basePath) {
        this.basePath = basePath;
    }
    public String getMethod() {
        return method;
    }
    public void setMethod(String method) {
        this.method = method;
    }
    public String getResource() {
        return resource;
    }
    public void setResource(String resource) {
        this.resource = resource;
    }
    public List<String> getActionPatterns() {
        return actionPatterns;
    }
    public void setActionPatterns(List<String> actionPatterns) {
        this.actionPatterns = actionPatterns;
    }
}
