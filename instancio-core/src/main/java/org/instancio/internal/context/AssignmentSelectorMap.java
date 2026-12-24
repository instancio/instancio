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
package org.instancio.internal.context;

import org.instancio.TargetSelector;
import org.instancio.generator.Generator;
import org.instancio.generator.GeneratorContext;
import org.instancio.generators.Generators;
import org.instancio.internal.assignment.GeneratorHolder;
import org.instancio.internal.assignment.InternalAssignment;
import org.instancio.internal.generators.BuiltInGenerators;
import org.instancio.internal.nodes.InternalNode;
import org.instancio.internal.selectors.ElementOfDescriptor;
import org.instancio.internal.selectors.PredicateSelectorImpl;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;

final class AssignmentSelectorMap {

    private final Generators generators;
    private final GeneratorInitialiser generatorInitialiser;
    private final SelectorMap<InternalAssignment> byDestination;
    private final SelectorMap<InternalAssignment> byOrigin;

    AssignmentSelectorMap(final GeneratorContext generatorContext, final ElementOfState elementOfState) {
        generators = new BuiltInGenerators(generatorContext);
        generatorInitialiser = new GeneratorInitialiser(generatorContext);
        byDestination = SelectorMapImpl.create(elementOfState);
        byOrigin = SelectorMapImpl.create(elementOfState);
    }

    void put(final InternalAssignment assignment) {
        final InternalAssignment resolved = initialiseGenerator(assignment);
        // Preserve declaration order across overlapping selectors. SelectorMap
        // handles both priority and reverse insertion order for equal priorities.
        byDestination.put(resolved.getDestination(), resolved);
        byOrigin.put(resolved.getOrigin(), resolved);
    }

    private InternalAssignment initialiseGenerator(final InternalAssignment assignment) {
        final GeneratorHolder holder = assignment.getGeneratorHolder();
        if (holder == null) {
            return assignment;
        }
        final Generator<?> generator = generatorInitialiser.initGenerator(
                assignment.getDestination(), holder.getGenerator(generators));

        return assignment.toBuilder().generatorHolder(GeneratorHolder.of(generator)).build();
    }

    Map<TargetSelector, Class<?>> getSubtypeMap() {
        return Collections.unmodifiableMap(generatorInitialiser.getSubtypeMap());
    }

    SelectorMap<InternalAssignment> byDestination() {
        return byDestination;
    }

    SelectorMap<InternalAssignment> byOrigin() {
        return byOrigin;
    }

    /**
     * Marks every elementOf assignment selector (origin and destination) whose container predicate
     * matches {@code containerNode} as "used", so a container that exists but is empty or has null
     * elements doesn't cause its selectors to be reported as unused.
     */
    void markSelectorsUsedForContainer(final InternalNode containerNode) {
        markMatchingSelectorsUsed(byDestination, containerNode);
        markMatchingSelectorsUsed(byOrigin, containerNode);
    }

    private static <V> void markMatchingSelectorsUsed(
            final SelectorMap<V> map, final InternalNode containerNode) {

        for (SelectorMap.SelectorEntry<V> entry : map) {
            final PredicateSelectorImpl ps = (PredicateSelectorImpl) entry.selector();
            final ElementOfDescriptor eod = ps.getElementOfDescriptor();
            if (eod != null && eod.matchesContainer(containerNode)) {
                map.markSelectorUsed(entry.selector());
            }
        }
    }

    /**
     * Returns the first elementOf assignment selector (origin or destination) whose container
     * predicate matches {@code containerNode}, or {@code null} if none. Used to fail fast when an
     * elementOf cross-element assignment targets a non-indexed collection (e.g. Set): such usage
     * can never work, so it is reported regardless of {@code lenient()}.
     */
    @Nullable
    TargetSelector findElementOfSelectorForContainer(final InternalNode containerNode) {
        final TargetSelector fromDestination =
                findMatchingElementOfSelector(byDestination, containerNode);

        return fromDestination != null
                ? fromDestination
                : findMatchingElementOfSelector(byOrigin, containerNode);
    }

    @Nullable
    private static <V> TargetSelector findMatchingElementOfSelector(
            final SelectorMap<V> map, final InternalNode containerNode) {

        for (SelectorMap.SelectorEntry<V> entry : map) {
            final PredicateSelectorImpl selector = (PredicateSelectorImpl) entry.selector();
            final ElementOfDescriptor eod = selector.getElementOfDescriptor();
            if (eod != null && eod.matchesContainer(containerNode)) {
                return selector;
            }
        }
        return null;
    }
}
