package com.SmartAG.utils;

import com.SmartAG.utils.ToolProgressContext;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ExaSourceParser {

    private static final Pattern MARKDOWN_LINK = Pattern.compile(
            "\\[(?:[^\\]]{1,200})\\]\\((https?://[^)\\s]{5,})\\)"
    );

    private static final String SOURCES_PREFIX = "[SOURCES]";
    private static final String ENTRY_SEPARATOR = ";;;";
    private static final String FIELD_SEPARATOR = "|||";
    private static final int MAX_SOURCES = 8;

    private ExaSourceParser() {
    }

    public static List<String[]> extractUrls(String text) {
        Set<String> seen = new HashSet<>();
        List<String[]> result = new ArrayList<>();
        Matcher matcher = MARKDOWN_LINK.matcher(text);
        while (matcher.find()) {
            String url = matcher.group(1);
            if (seen.add(url) && result.size() < MAX_SOURCES) {
                result.add(new String[]{url, ""});
            }
        }
        return result;
    }

    public static String encodeSources(List<String[]> sources) {
        if (sources == null || sources.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(SOURCES_PREFIX);
        for (int i = 0; i < sources.size(); i++) {
            if (i > 0) sb.append(ENTRY_SEPARATOR);
            sb.append(sources.get(i)[0]).append(FIELD_SEPARATOR).append(sources.get(i)[1]);
        }
        return sb.toString();
    }

    public static void emitSources(String response) {
        List<String[]> sources = extractUrls(response);
        if (!sources.isEmpty()) {
            ToolProgressContext.emit(encodeSources(sources));
        }
    }
}
