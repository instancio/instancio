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
package org.instancio.test.features.assign;

import org.instancio.Instancio;
import org.instancio.junit.InstancioExtension;
import org.instancio.test.support.tags.Feature;
import org.instancio.test.support.tags.FeatureTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Assign.valueOf;
import static org.instancio.Select.field;

@FeatureTag(Feature.ASSIGN)
@ExtendWith(InstancioExtension.class)
class AssignDelayedValueTest {
    private record Pair(String a, String b) {}

    private record Four(String a, String b, String c, String d) {}

    @Test
    void constructorRetriesUntilAnEntirePassMakesNoProgress() {
        final Four result = Instancio.of(Four.class)
                .set(field(Four::d), "x")
                .assign(valueOf(Four::d).to(Four::a),
                        valueOf(Four::a).to(Four::b),
                        valueOf(Four::b).to(Four::c))
                .create();

        assertThat(result).isEqualTo(new Four("x", "x", "x", "x"));
    }

    @Test
    void filterSeesTheCopiedValueWhenTheDestinationComesFirst() {
        final Pair result = Instancio.of(Pair.class)
                .set(field(Pair::b), "x")
                .filter(field(Pair::a), "x"::equals)
                .assign(valueOf(Pair::b).to(Pair::a))
                .create();

        assertThat(result.a()).isEqualTo("x");
    }
}
