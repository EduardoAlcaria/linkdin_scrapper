package com.eduardo.linkedinscraper.infrastructure.linkedin;

import java.util.regex.Pattern;

public final class JobFilter {

    private static final Pattern NEGATIVE = Pattern.compile(
            "\\b(javascript|js|react|node|angular|vue|python|django|\\.net|c#|php|golang|ruby)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern JAVA = Pattern.compile("\\bjava\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern BACKEND_SIGNAL = Pattern.compile(
            "\\b(backend|back-end|spring|microservic\\w*|engineer|developer|desenvolvedor)\\b",
            Pattern.CASE_INSENSITIVE);

    private JobFilter() {
    }

    public static boolean isJavaBackend(String title) {
        return isJavaBackend(title, "");
    }

    public static boolean isJavaBackend(String title, String description) {
        String blob = title + "\n" + description;
        if (!JAVA.matcher(blob).find()) {
            return false;
        }
        if (NEGATIVE.matcher(title).find()
                && !JAVA.matcher(title).find()
                && !JAVA.matcher(description).find()) {
            return false;
        }
        return BACKEND_SIGNAL.matcher(blob).find();
    }
}
