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
package org.instancio.test.jackson.feed;

import org.instancio.Instancio;
import org.instancio.feed.Feed;
import org.instancio.feed.FeedSpec;
import org.instancio.junit.InstancioExtension;
import org.instancio.junit.WithSettings;
import org.instancio.settings.FeedDataEndAction;
import org.instancio.settings.FeedFormatType;
import org.instancio.settings.Keys;
import org.instancio.settings.Settings;
import org.instancio.test.support.tags.Feature;
import org.instancio.test.support.tags.FeatureTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that JSON array and object values can be mapped
 * to {@link List} and {@link Map} feed spec types.
 * See <a href="https://github.com/instancio/instancio/issues/1337">issue #1337</a>.
 */
@FeatureTag(Feature.FEED)
@ExtendWith(InstancioExtension.class)
class FeedSpecListAndMapJacksonTest {

    @WithSettings
    private final Settings settings = Settings.create()
            .set(Keys.FEED_DATA_END_ACTION, FeedDataEndAction.RECYCLE);


    private static final String DATA = """
            [{
               "list": ["string1", "string2"],
               "map": {"key1": "value1"}
            }]
            """;

    @Feed.FormatType(FeedFormatType.JSON)
    @Feed.Source(string = DATA)
    private interface SampleFeed extends Feed {
        FeedSpec<List<String>> list();

        FeedSpec<Map<String, String>> map();
    }

    @Test
    void listSpec() {
        final SampleFeed feed = Instancio.createFeed(SampleFeed.class);

        assertThat(feed.list().get())
                .isEqualTo(feed.spec("list", List.class).get())
                .isEqualTo(List.of("string1", "string2"));
    }

    @Test
    void mapSpec() {
        final SampleFeed feed = Instancio.createFeed(SampleFeed.class);

        assertThat(feed.map().get())
                .isEqualTo(feed.spec("map", Map.class).get())
                .isEqualTo(Map.of("key1", "value1"));
    }
}
