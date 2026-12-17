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
package org.instancio.internal.feed.json;

import org.instancio.internal.feed.AbstractFeed;
import org.instancio.internal.feed.DataStore;
import org.instancio.internal.feed.InternalFeedContext;
import org.instancio.internal.util.Verify;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;

class JsonFeed extends AbstractFeed<JsonNode> {

    // Lazy singleton, similar to JsonDataLoader: JSON feeds require Jackson,
    // which is an optional dependency of instancio-core
    private static final class Holder {
        private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    }

    JsonFeed(
            final InternalFeedContext<?> feedContext,
            final DataStore<JsonNode> dataStore) {

        super(feedContext, dataStore);
    }

    @Nullable
    @Override
    protected String getValue(final String propertyKey) {
        // We don't need the value, just fail if property key not found
        getPropertyIndex(propertyKey);
        final JsonNode currentEntry = Verify.notNull(getCurrentEntry(),
                "currentEntry is null; propertyKey: %s", propertyKey);

        final JsonNode node = currentEntry.get(propertyKey);
        if (node == null) {
            return null;
        }
        // Keep arrays and objects as JSON so they can be converted
        // to collection and map target types
        return node.isValueNode() ? node.asString() : node.toString();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Override
    protected <T> Function<String, T> getConverter(final Class<T> targetType) {
        if (Collection.class.isAssignableFrom(targetType)
                || Map.class.isAssignableFrom(targetType)) {
            return value -> (T) Holder.OBJECT_MAPPER.readValue(value, (Class) targetType);
        }
        return super.getConverter(targetType);
    }
}
