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
package org.instancio.internal.generator.domain.id.pol;

import org.instancio.Random;
import org.instancio.generator.GeneratorContext;
import org.instancio.generator.specs.pol.NipSpec;
import org.instancio.internal.util.NumberUtils;

import java.util.List;

public class NipGenerator extends WeightsModCheckGenerator implements NipSpec {

    private static final List<Integer> NIP_WEIGHTS = List.of(6, 5, 7, 2, 3, 4, 5, 6, 7);

    public NipGenerator(final GeneratorContext context) {
        super(context);
    }

    @Override
    public String apiMethod() {
        return "nip()";
    }

    @Override
    public NipGenerator nullable() {
        super.nullable();
        return this;
    }

    @Override
    protected String payload(final Random random, final int length) {
        final String payload = super.payload(random, length);
        if (modulo(payload) < 10) {
            return payload;
        }
        // Remainder 10 has no check digit, so no NIP uses it. Every weight is coprime with 11,
        // so changing one digit always changes the remainder.
        final int last = NumberUtils.toDigitInt(payload.charAt(length - 1));
        return payload.substring(0, length - 1) + (last + 1) % 10;
    }

    @Override
    protected List<Integer> weights() {
        return NIP_WEIGHTS;
    }
}
