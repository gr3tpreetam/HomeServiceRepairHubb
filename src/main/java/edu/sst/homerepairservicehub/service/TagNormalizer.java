package edu.sst.homerepairservicehub.service;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Package-private utility for normalizing tag collections before persistence.
 */
final class TagNormalizer {

    private TagNormalizer() {
    }

    static Set<String> normalize(Set<String> rawTags) {
        if (rawTags == null) {
            return new LinkedHashSet<>();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : rawTags) {
            if (tag != null) {
                String trimmed = tag.trim();
                if (!trimmed.isEmpty()) {
                    normalized.add(trimmed);
                }
            }
        }
        return normalized;
    }
}
