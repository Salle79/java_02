package com.example.acl.engine;

import com.example.acl.model.AclRule;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Simple custom ACL engine that supports REST (method + base path) and method-based (resource + action) access rules.
 *
 * Rules are loaded from JSON documents. For performance, exact matches are stored in HashMaps and
 * wildcard patterns are compiled into regexes for quick evaluation. Lookup for exact matches is O(1),
 * and pattern evaluation is optimized by pre-compiling regex patterns.
 */
public class CustomAclEngine {

    /**
     * REST exact rules: method -> path -> list of rules
     */
    private final Map<String, Map<String, List<AclRule>>> restExactRules = new HashMap<>();
    /**
     * REST wildcard rules: method -> list of compiled pattern+rule pairs
     */
    private final Map<String, List<PatternRule>> restPatternRules = new HashMap<>();
    /**
     * Method-based rules: resource -> list of compiled action-pattern+rule pairs
     */
    private final Map<String, List<MethodRule>> methodRules = new HashMap<>();

    /**
     * Load ACL rules from a JSON structure. The JSON should have a top-level "acl" array.
     */
    public void loadModuleFromJson(String json) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(json);
        JsonNode aclArray = root.get("acl");
        if (aclArray != null && aclArray.isArray()) {
            for (JsonNode ruleNode : aclArray) {
                parseRule(ruleNode);
            }
        }
    }

    private void parseRule(JsonNode node) throws IOException {
        AclRule rule = new AclRule();
        // Determine whether it's REST or method-based by field presence
        if (node.has("basePath")) {
            rule.setBasePath(node.get("basePath").asText());
            if (node.has("method")) {
                rule.setMethod(node.get("method").asText().toUpperCase());
            }
        }
        if (node.has("resource")) {
            rule.setResource(node.get("resource").asText());
        }
        if (node.has("action")) {
            ObjectMapper mapper = new ObjectMapper();
            List<String> actions = mapper.convertValue(node.get("action"), new TypeReference<List<String>>() {
            });
            rule.setActionPatterns(actions);
        }
        if (node.has("access")) {
            JsonNode accessNode = node.get("access");
            if (accessNode.has("path")) {
                rule.setAccessPath(accessNode.get("path").asText());
            }
            if (accessNode.has("permission")) {
                rule.setPermission(accessNode.get("permission").asText());
            }
        }
        addRule(rule);
    }

    /**
     * Adds a rule to the internal structures.
     */
    public void addRule(AclRule rule) {
        // A rule with actions is considered method‑based (resource + action) rather than REST.
        boolean hasActions = rule.getActionPatterns() != null && !rule.getActionPatterns().isEmpty();

        if (hasActions) {
            // Use rule.getResource() if present; otherwise fall back to basePath as the resource key.
            String resourceKey = (rule.getResource() != null ? rule.getResource() : rule.getBasePath());
            methodRules.computeIfAbsent(resourceKey, k -> new ArrayList<>())
                    .add(new MethodRule(rule.getActionPatterns(), rule));
            return; // do not add to REST structures
        }

        // Only process as REST rule when there is no action list
        if (rule.getBasePath() != null) {
            String method = rule.getMethod() != null ? rule.getMethod().toUpperCase() : "*";
            boolean isPattern = rule.getBasePath().contains("*")
                    || rule.getBasePath().contains(".")
                    || rule.getBasePath().contains("\\");
            if (!isPattern) {
                restExactRules.computeIfAbsent(method, k -> new HashMap<>())
                        .computeIfAbsent(rule.getBasePath(), k -> new ArrayList<>())
                        .add(rule);
            } else {
                restPatternRules.computeIfAbsent(method, k -> new ArrayList<>())
                        .add(new PatternRule(Pattern.compile(rule.getBasePath()), rule));
            }
        }
    }

    /**
     * Check if a user with the given permissions can access a REST endpoint.
     *
     * @param httpMethod      HTTP method (e.g. GET, POST)
     * @param path            the request path (e.g. schedule/jobs/123)
     * @param userPermissions a set of strings representing the user's permissions in the form "path:Permission"
     */
    public boolean canAccessRest(String httpMethod, String path, Set<String> userPermissions) {
        String method = httpMethod.toUpperCase();
        // 1. Exact match (O(1))
        Map<String, List<AclRule>> methodRulesMap = restExactRules.get(method);
        if (methodRulesMap != null) {
            List<AclRule> rules = methodRulesMap.get(path);
            if (rules != null) {
                for (AclRule rule : rules) {
                    if (hasRequiredPermission(rule, userPermissions)) {
                        return true;
                    }
                }
            }
        }
        // 2. Pattern match
        List<PatternRule> patterns = restPatternRules.get(method);
        if (patterns != null) {
            for (PatternRule pr : patterns) {
                if (pr.pattern.matcher(path).matches()) {
                    if (hasRequiredPermission(pr.rule, userPermissions)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Check if a user with the given permissions can invoke a method on a resource.
     *
     * @param resource        fully qualified resource name
     * @param action          method name or action
     * @param userPermissions a set of strings representing the user's permissions in the form "path:Permission"
     */
    public boolean canAccessMethod(String resource, String action, Set<String> userPermissions) {
        List<MethodRule> rulesForResource = methodRules.get(resource);
        if (rulesForResource != null) {
            for (MethodRule mr : rulesForResource) {
                for (Pattern pattern : mr.actionPatterns) {
                    if (pattern.matcher(action).matches()) {
                        if (hasRequiredPermission(mr.rule, userPermissions)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private boolean hasRequiredPermission(AclRule rule, Set<String> userPermissions) {
        String required = rule.getAccessPath() + ":" + rule.getPermission();
        return userPermissions.contains(required);
    }

    /**
     * Helper class to hold compiled regex pattern for REST base paths.
     */
    private static class PatternRule {
        private final Pattern pattern;
        private final AclRule rule;

        PatternRule(Pattern pattern, AclRule rule) {
            this.pattern = pattern;
            this.rule = rule;
        }
    }

    /**
     * Helper class to hold compiled regex patterns for method actions.
     */
    private static class MethodRule {
        private final List<Pattern> actionPatterns;
        private final AclRule rule;

        MethodRule(List<String> patterns, AclRule rule) {
            this.actionPatterns = new ArrayList<>();
            if (patterns != null) {
                for (String p : patterns) {
                    if (p == null) continue;
                    String regex;
                    // Treat "*" or "*.*" as ".*" (match any action)
                    if ("*".equals(p) || "*.*".equals(p)) {
                        regex = ".*";
                    } else {
                        regex = p;
                    }
                    this.actionPatterns.add(Pattern.compile(regex));
                }
            }
            this.rule = rule;
        }
    }
}
