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
package org.instancio.test.jackson.feed.applyfeed;

import org.instancio.Instancio;
import org.instancio.feed.Feed;
import org.instancio.junit.InstancioExtension;
import org.instancio.settings.FeedFormatType;
import org.instancio.test.support.pojo.feed.FeedWithTag;
import org.instancio.test.support.tags.Feature;
import org.instancio.test.support.tags.FeatureTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.root;

@FeatureTag({Feature.FEED, Feature.APPLY_FEED})
@ExtendWith(InstancioExtension.class)
class ApplyFeedDataSourceJacksonTest {

    private static final String DATA = """
            [{
               "tag": "EN",
               "id": "101",
               "field1": "D_101",
               "field2": "F_101"
            }]
            """;

    private static final String LIST_DATA = """
            [{
               "tag": "EN",
               "id": "101",
               "field1": "D_101",
               "field2": "F_101",
               "list": ["string1", "string2"]
            }]
            """;

    private static final String MAP_DATA = """
            [{
               "tag": "EN",
               "id": "101",
               "field1": "D_101",
               "field2": "F_101",
               "map": {"key1": "value1"}
            }]
            """;

    @Feed.FormatType(FeedFormatType.JSON)
    @Feed.Source(string = DATA)
    private interface SampleFeed extends Feed {}

    @Feed.FormatType(FeedFormatType.JSON)
    @Feed.Source(string = LIST_DATA)
    private interface ListFeed extends Feed {}

    @Feed.FormatType(FeedFormatType.JSON)
    @Feed.Source(string = MAP_DATA)
    private interface MapFeed extends Feed {}

    @Test
    void feedClass() {
        final SampleFeed feed = Instancio.createFeed(SampleFeed.class);

        final FeedWithTag result = Instancio.of(FeedWithTag.class)
                .applyFeed(root(), feed)
                .create();

        assertThat(result.getTag()).isEqualTo("EN");
        assertThat(result.getId()).isEqualTo(101);
        assertThat(result.getField1()).isEqualTo("D_101");
        assertThat(result.getField2()).isEqualTo("F_101");
    }

    @Test
    void listField() {
        final ListFeed feed = Instancio.createFeed(ListFeed.class);

        final FeedWithList result = Instancio.of(FeedWithList.class)
                .applyFeed(root(), feed)
                .create();

        assertThat(result.getTag()).isEqualTo("EN");
        assertThat(result.getId()).isEqualTo(101);
        assertThat(result.getField1()).isEqualTo("D_101");
        assertThat(result.getField2()).isEqualTo("F_101");
        assertThat(result.getList()).isEqualTo(List.of("string1", "string2"));
    }

    @Test
    void mapField() {
        final MapFeed feed = Instancio.createFeed(MapFeed.class);

        final FeedWithMap result = Instancio.of(FeedWithMap.class)
                .applyFeed(root(), feed)
                .create();

        assertThat(result.getTag()).isEqualTo("EN");
        assertThat(result.getId()).isEqualTo(101);
        assertThat(result.getField1()).isEqualTo("D_101");
        assertThat(result.getField2()).isEqualTo("F_101");
        assertThat(result.getMap()).isEqualTo(Map.of("key1", "value1"));
    }

    @SuppressWarnings("NullAway.Init")
    private static class FeedWithList {

        private String tag;
        private Integer id;
        private String field1;
        private String field2;
        private List<String> list;

        public String getTag() { return tag; }

        public void setTag(String tag) { this.tag = tag; }

        public Integer getId() { return id; }

        public void setId(Integer id) { this.id = id; }

        public String getField1() { return field1; }

        public void setField1(String field1) { this.field1 = field1; }

        public String getField2() { return field2; }

        public void setField2(String field2) { this.field2 = field2; }

        public List<String> getList() { return list; }

        public void setList(List<String> list) { this.list = list; }
    }

    @SuppressWarnings("NullAway.Init")
    private static class FeedWithMap {

        private String tag;
        private Integer id;
        private String field1;
        private String field2;
        private Map<String, String> map;

        public String getTag() { return tag; }

        public void setTag(String tag) { this.tag = tag; }

        public Integer getId() { return id; }

        public void setId(Integer id) { this.id = id; }

        public String getField1() { return field1; }

        public void setField1(String field1) { this.field1 = field1; }

        public String getField2() { return field2; }

        public void setField2(String field2) { this.field2 = field2; }

        public Map<String, String> getMap() { return map; }

        public void setMap(Map<String, String> map) { this.map = map; }
    }
}
