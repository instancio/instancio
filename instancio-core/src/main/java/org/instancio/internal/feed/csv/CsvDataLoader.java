/*
 * Copyright 2022-2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.instancio.internal.feed.csv;

import org.instancio.feed.DataSource;
import org.instancio.internal.feed.DataLoader;
import org.instancio.settings.FeedDataTrim;
import org.jspecify.annotations.Nullable;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.instancio.settings.FeedDataTrim.UNQUOTED;

/**
 * A basic CSV parser. Quoted values may contain the delimiter.
 * Inside a quoted value, {@code ""} stands for one {@code "}, as in RFC 4180.
 * A quote that does not start a value is kept as a normal character.
 * Line breaks inside quoted values and backslash escapes are not supported.
 */
public final class CsvDataLoader implements DataLoader<List<String[]>> {

    private static final String UTF8_BOM = "\uFEFF";

    private record CacheKey(Object sourceKey, @Nullable String commentPrefix, char delimiter, FeedDataTrim trim) {}

    private final FeedDataTrim feedDataTrim;
    private final @Nullable String commentPrefix;
    private final char delimiter;

    CsvDataLoader(final InternalCsvFormatOptions formatOptions) {
        this.feedDataTrim = formatOptions.getFeedDataTrim();
        this.commentPrefix = formatOptions.getCommentPrefix();
        this.delimiter = formatOptions.getDelimiter();
    }

    @Override
    public Object getCacheKey(final Object sourceKey) {
        return new CacheKey(sourceKey, commentPrefix, delimiter, feedDataTrim);
    }

    @Override
    public List<String[]> load(final DataSource dataSource) throws Exception {
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(getInputStream(dataSource), StandardCharsets.UTF_8))) {

            final List<String[]> results = new ArrayList<>();

            String line;
            boolean firstLine = true;
            while ((line = br.readLine()) != null) { //NOPMD
                if (firstLine) {
                    firstLine = false;
                    if (line.startsWith(UTF8_BOM)) {
                        line = line.substring(UTF8_BOM.length());
                    }
                }
                if (line.isEmpty() || (commentPrefix != null && line.startsWith(commentPrefix))) {
                    continue;
                }
                String[] tokens = parseLine(line);
                results.add(tokens);
            }
            return results;
        }
    }

    @SuppressWarnings({"PMD.CyclomaticComplexity", "PMD.EmptyControlStatement"})
    private String[] parseLine(String line) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inQuotes = false;
        boolean isQuotedToken = false;
        int index = 0;
        while (index < line.length()) {
            char currentChar = line.charAt(index);

            if (inQuotes && currentChar == '"' && isQuoteAt(line, index + 1)) {
                currentToken.append('"');
                index++;
            } else if (inQuotes && currentChar == '"') {
                inQuotes = false;
            } else if (currentChar == '"' && !isQuotedToken && currentToken.toString().isBlank()) {
                // whitespace before the opening quote is dropped
                inQuotes = true;
                isQuotedToken = true;
                currentToken.setLength(0);
            } else if (currentChar == delimiter && !inQuotes) {
                tokens.add(trimToken(currentToken.toString(), isQuotedToken));
                currentToken.setLength(0);
                isQuotedToken = false;
            } else if (currentChar == ' ' && !inQuotes && isQuotedToken) {
                // leading whitespaces after quote are skipped
            } else {
                currentToken.append(currentChar);
            }
            index++;
        }
        tokens.add(trimToken(currentToken.toString(), isQuotedToken));

        return tokens.toArray(new String[0]);
    }

    private static boolean isQuoteAt(String line, int index) {
        return index < line.length() && line.charAt(index) == '"';
    }

    @Nullable
    private String trimToken(String token, boolean isQuotedToken) {
        if (token.isEmpty()) {
            return null;
        }
        if (!isQuotedToken && feedDataTrim == UNQUOTED) {
            return token.trim();
        }
        return token;
    }
}
