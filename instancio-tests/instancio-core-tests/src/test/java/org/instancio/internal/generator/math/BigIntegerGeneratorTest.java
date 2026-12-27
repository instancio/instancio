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
package org.instancio.internal.generator.math;

import org.instancio.internal.generator.AbstractGeneratorTestTemplate;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BigIntegerGeneratorTest extends AbstractGeneratorTestTemplate<BigInteger, BigIntegerGenerator> {

    @Override
    protected String getApiMethod() {
        return "bigInteger()";
    }

    @Override
    protected BigIntegerGenerator generator() {
        return new BigIntegerGenerator(getGeneratorContext());
    }

    @Test
    void rangeProducesMoreThan100DistinctValuesAndIncludesNonMultiplesOfTen() {
        final BigIntegerGenerator gen = generator();
        gen.range(BigInteger.ZERO, BigInteger.valueOf(1000));

        final Set<BigInteger> distinct = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            final BigInteger value = gen.generate(random);
            assertThat(value).isBetween(BigInteger.ZERO, BigInteger.valueOf(1000));
            distinct.add(value);
        }

        assertThat(distinct).hasSizeGreaterThan(100);
        assertThat(distinct.stream().anyMatch(v -> v.mod(BigInteger.TEN).signum() != 0)).isTrue();
    }

    @Test
    void equalMinAndMaxAlwaysReturnsBound() {
        final BigIntegerGenerator gen = generator();
        final BigInteger bound = BigInteger.valueOf(42);
        gen.range(bound, bound);

        for (int i = 0; i < 10; i++) {
            assertThat(gen.generate(random)).isEqualTo(bound);
        }
    }

    @Test
    void wideRangeExceedingLongBoundsGeneratesDistinctValuesWithinRange() {
        final BigIntegerGenerator gen = generator();
        final BigInteger min = BigInteger.ONE.shiftLeft(80).negate();
        final BigInteger max = BigInteger.ONE.shiftLeft(80);
        gen.range(min, max);

        final Set<BigInteger> distinct = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            final BigInteger value = gen.generate(random);
            assertThat(value).isBetween(min, max);
            distinct.add(value);
        }
        assertThat(distinct).hasSizeGreaterThan(90);
    }
}
