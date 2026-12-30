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
package org.instancio.test.features.feed;

import org.instancio.Instancio;
import org.instancio.feed.Feed;
import org.instancio.junit.InstancioExtension;
import org.instancio.junit.WithSettings;
import org.instancio.settings.FeedDataAccess;
import org.instancio.settings.FeedDataTrim;
import org.instancio.settings.Keys;
import org.instancio.settings.Settings;
import org.instancio.test.support.pojo.feed.FeedWithTag;
import org.instancio.test.support.tags.Feature;
import org.instancio.test.support.tags.FeatureTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.root;

/**
 * Verifies that feeds using the same data source respect their own tag keys and CSV format options.
 */
@FeatureTag({Feature.FEED, Feature.APPLY_FEED})
@ExtendWith(InstancioExtension.class)
class FeedCachingTest {

    private static final String RESOURCE = "data/FeedWithTag.csv";

    @WithSettings
    private final Settings settings = Settings.create()
            .set(Keys.FEED_DATA_ACCESS, FeedDataAccess.RANDOM)
            .set(Keys.FEED_TAG_KEY, "tag");

    @Feed.Source(resource = RESOURCE)
    private interface SampleFeed extends Feed {}

    @Test
    void dataSourceFromAnnotation() {
        final SampleFeed feed1 = Instancio.ofFeed(SampleFeed.class)
                .withTagValue("EN")
                .create();

        final SampleFeed feed2 = Instancio.ofFeed(SampleFeed.class)
                .withTagKey("id")
                .withTagValue("203")
                .create();

        assertThat(feed1.stringSpec("tag").get()).isEqualTo("EN");
        assertThat(feed2.stringSpec("id").get()).isEqualTo("203");
    }

    @Test
    void dataSourceFromBuilder() {
        final Feed feed1 = Instancio.ofFeed(Feed.class)
                .withDataSource(source -> source.ofResource(RESOURCE))
                .withTagValue("EN")
                .create();

        final Feed feed2 = Instancio.ofFeed(Feed.class)
                .withDataSource(source -> source.ofResource(RESOURCE))
                .withTagKey("id")
                .withTagValue("203")
                .create();

        assertThat(feed1.stringSpec("tag").get()).isEqualTo("EN");
        assertThat(feed2.stringSpec("id").get()).isEqualTo("203");
    }

    @Test
    void dataSourceFromBuilder_applyFeed_resource() {
        final FeedWithTag feed1 = Instancio.of(FeedWithTag.class)
                .applyFeed(root(), feed -> feed.ofResource(RESOURCE)
                        .withTagValue("EN"))
                .create();

        final FeedWithTag feed2 = Instancio.of(FeedWithTag.class)
                .applyFeed(root(), feed -> feed.ofResource(RESOURCE)
                        .withTagKey("id")
                        .withTagValue("203"))
                .create();

        assertThat(feed1.getTag()).isEqualTo("EN");
        assertThat(feed2.getId()).isEqualTo(203);
    }

    @Test
    void dataSourceFromBuilder_applyFeed_class() {
        final FeedWithTag feed1 = Instancio.of(FeedWithTag.class)
                .applyFeed(root(), feed -> feed.of(SampleFeed.class)
                        .withTagValue("EN"))
                .create();

        final FeedWithTag feed2 = Instancio.of(FeedWithTag.class)
                .applyFeed(root(), feed -> feed.of(SampleFeed.class)
                        .withTagKey("id")
                        .withTagValue("203"))
                .create();

        assertThat(feed1.getTag()).isEqualTo("EN");
        assertThat(feed2.getId()).isEqualTo(203);
    }

    @Feed.Source(string = "value\n#first\nsecond")
    private interface HashFirst extends Feed {}

    @Feed.Source(string = "value\n#first\nsecond")
    private interface SlashesFirst extends Feed {}

    @Test
    void differentCommentPrefixes() {
        assertThat(firstValue(HashFirst.class, "#")).isEqualTo("second");
        assertThat(firstValue(HashFirst.class, "//")).isEqualTo("#first");
    }

    @Test
    void differentCommentPrefixesInReverseOrder() {
        assertThat(firstValue(SlashesFirst.class, "//")).isEqualTo("#first");
        assertThat(firstValue(SlashesFirst.class, "#")).isEqualTo("second");
    }

    private static String firstValue(Class<? extends Feed> feedClass, String prefix) {
        return Instancio.ofFeed(feedClass)
                .dataAccess(FeedDataAccess.SEQUENTIAL)
                .formatOptions(format -> format.csv().commentPrefix(prefix))
                .create()
                .stringSpec("value").get();
    }

    @Feed.Source(string = "value\n  foo  ")
    private interface PaddedValue extends Feed {}

    @Test
    void differentTrimSettings() {
        final Feed trimmed = Instancio.ofFeed(PaddedValue.class)
                .withSetting(Keys.FEED_DATA_TRIM, FeedDataTrim.UNQUOTED)
                .create();
        final Feed untrimmed = Instancio.ofFeed(PaddedValue.class)
                .withSetting(Keys.FEED_DATA_TRIM, FeedDataTrim.NONE)
                .create();

        assertThat(trimmed.stringSpec("value").get()).isEqualTo("foo");
        assertThat(untrimmed.stringSpec("value").get()).isEqualTo("  foo  ");
    }

    @Feed.Source(string = "value,other;value\nfoo,bar;baz")
    private interface DelimitedValues extends Feed {}

    @Test
    void differentDelimiters() {
        final Feed comma = Instancio.ofFeed(DelimitedValues.class)
                .formatOptions(format -> format.csv().delimiter(','))
                .create();
        final Feed semicolon = Instancio.ofFeed(DelimitedValues.class)
                .formatOptions(format -> format.csv().delimiter(';'))
                .create();

        assertThat(comma.stringSpec("value").get()).isEqualTo("foo");
        assertThat(semicolon.stringSpec("value").get()).isEqualTo("baz");
    }

    @Test
    void equivalentCsvOptionsReuseParsedData(@TempDir final Path dir) throws IOException {
        final Path file = dir.resolve("feed.csv");
        Files.writeString(file, "value\nfirst");
        final Feed original = Instancio.ofFeed(Feed.class)
                .withDataSource(source -> source.ofFile(file))
                .create();
        assertThat(original.stringSpec("value").get()).isEqualTo("first");

        // Change the file contents so a second read can be distinguished from a cache hit.
        Files.writeString(file, "value\nsecond");
        final Feed equivalent = Instancio.ofFeed(Feed.class)
                .withDataSource(source -> source.ofFile(file))
                .formatOptions(format -> format.csv().delimiter(',').trim(FeedDataTrim.UNQUOTED))
                .create();
        assertThat(equivalent.stringSpec("value").get()).isEqualTo("first");
    }
}
