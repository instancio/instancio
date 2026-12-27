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
package org.instancio.internal.generator.lang;

import org.instancio.internal.generator.AbstractGeneratorTestTemplate;
import org.instancio.settings.Keys;
import org.instancio.settings.Settings;
import org.instancio.test.support.tags.Feature;
import org.instancio.test.support.tags.FeatureTag;
import org.instancio.test.support.tags.NonDeterministicTag;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@NonDeterministicTag
@FeatureTag(Feature.SETTINGS)
class StringBuilderGeneratorTest extends AbstractGeneratorTestTemplate<StringBuilder, StringBuilderGenerator> {
    private static final int MIN_LENGTH = 3;
    private static final int MAX_LENGTH = 5;

    private final Settings settings = Settings.defaults()
            .set(Keys.STRING_MIN_LENGTH, MIN_LENGTH)
            .set(Keys.STRING_MAX_LENGTH, MAX_LENGTH)
            .lock();

    private final StringBuilderGenerator generator = new StringBuilderGenerator(getGeneratorContext());

    @Override
    protected @Nullable String getApiMethod() {
        return null;
    }

    @Override
    protected StringBuilderGenerator generator() {
        return generator;
    }

    @Override
    public Settings getSettings() {
        return settings;
    }

    @Test
    void lengthShouldBeWithinMinAndMaxSettings() {
        final Stream<Integer> lengths = Stream.generate(() -> generator.generate(random))
                .limit(SAMPLE_SIZE)
                .map(StringBuilder::length);

        assertThat(lengths).containsOnly(MIN_LENGTH, 4, MAX_LENGTH);
    }
}
