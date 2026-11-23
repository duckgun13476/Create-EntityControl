package com.Pink_Cats.createentitycontrol.addition;

import java.util.regex.Pattern;

public final class BlockNamespaceSelector {
    private static final Pattern WILDCARD = Pattern.compile("[a-z0-9_.-]+:\\*");

    private BlockNamespaceSelector() {
    }

    public static boolean isWildcard(String selector) {
        return selector != null && selector.endsWith(":*");
    }

    public static boolean isValid(String selector) {
        return WILDCARD.matcher(selector).matches();
    }

    public static boolean matches(String selector, String blockId) {
        int namespaceEnd = selector.length() - 2;
        return namespaceEnd > 0 && blockId.indexOf(':') == namespaceEnd
                && blockId.regionMatches(0, selector, 0, namespaceEnd);
    }
}
