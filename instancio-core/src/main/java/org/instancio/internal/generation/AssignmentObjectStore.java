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
package org.instancio.internal.generation;

import org.instancio.documentation.VisibleForTesting;
import org.instancio.internal.assignment.InternalAssignment;
import org.instancio.internal.context.ModelContext;
import org.instancio.internal.generator.GeneratorResult;
import org.instancio.internal.nodes.InternalNode;
import org.instancio.internal.selectors.ElementFrameStack;
import org.instancio.internal.selectors.ElementOfDescriptor;
import org.instancio.internal.selectors.PredicateSelectorImpl;
import org.instancio.internal.util.Sonar;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.IdentityHashMap;

import static java.util.Objects.requireNonNull;

/**
 * Stores generated origins for the assignments that depend on them.
 */
public class AssignmentObjectStore implements GenerationListener {
    private static final Logger LOG = LoggerFactory.getLogger(AssignmentObjectStore.class);

    // Delayed fields retain their original scope, even when retried from another element.
    public static final class Scope {
        private final @Nullable Scope parent;
        private final @Nullable InternalNode container;
        private @Nullable IdentityHashMap<InternalAssignment, GeneratorResult> values;

        private Scope(@Nullable final Scope parent, @Nullable final InternalNode container) {
            this.container = container;
            this.parent = parent;
        }

        private Scope parentScope() {
            return requireNonNull(parent);
        }

        private void put(final InternalAssignment assignment, final GeneratorResult result) {
            if (values == null) {
                values = new IdentityHashMap<>(2);
            }
            values.put(assignment, result);
        }

        @Nullable
        private GeneratorResult get(final InternalAssignment assignment) {
            return values == null ? null : values.get(assignment);
        }

        // Stop at the nearest common enclosing container, even if it has no
        // value yet. Looking farther up could pick up a previous row's origin.
        @Nullable
        @SuppressWarnings("ReferenceEquality")
        private GeneratorResult getShared(final InternalAssignment assignment, final InternalNode originContainer) {
            InternalNode ancestor = originContainer.getParent();
            Scope current = parentScope();
            while (current.container != null) {
                final InternalNode enclosing = current.container;
                while (ancestor != null && ancestor.getDepth() > enclosing.getDepth()) {
                    ancestor = ancestor.getParent();
                }
                if (ancestor == enclosing) { //NOPMD reference equality intended
                    break;
                }
                current = current.parentScope();
            }
            return current.get(assignment);
        }
    }

    private final ModelContext context;
    private Scope scope = new Scope(null, null);

    // Only node metadata is shared globally. Values belong to the individual
    // scope instances, which can outlive their containers during delayed writes.
    private @Nullable IdentityHashMap<InternalAssignment, InternalNode> originContainers;

    private boolean hasNewValues;

    private AssignmentObjectStore(final ModelContext context) {
        this.context = context;
    }

    public static AssignmentObjectStore create(final ModelContext context) {
        return context.getSelectorMaps().hasAssignments()
                ? new AssignmentObjectStore(context)
                : new NoopAssignmentObjectStore();
    }

    public boolean hasNewValues() {
        final boolean tmp = hasNewValues;
        hasNewValues = false;
        return tmp;
    }

    public Scope currentScope() {
        return scope;
    }

    public void restoreScope(final Scope captured) {
        scope = captured;
    }

    public void enterScope(final InternalNode container) {
        scope = new Scope(scope, container);
    }

    public void exitScope() {
        scope = scope.parentScope();
    }

    @Override
    public void objectCreated(final InternalNode node, final GeneratorResult result) {
        for (InternalAssignment assignment : context.getAssignmentsFrom(node)) {
            scope.put(assignment, result);
            hasNewValues = true;
            LOG.trace("Added {} for {}", result, assignment);

            final InternalNode container = scope.container;
            if (container != null && originDescriptor(assignment) != null) {
                if (originContainers == null) {
                    originContainers = new IdentityHashMap<>(2);
                }
                originContainers.put(assignment, container);
                for (Scope current = scope.parent; current != null; current = current.parent) {
                    current.put(assignment, result);
                }
                LOG.trace("Shared {} across elements for {}", result, assignment);
            }
        }
    }

    @Nullable
    private static ElementOfDescriptor originDescriptor(final InternalAssignment assignment) {
        return ((PredicateSelectorImpl) assignment.getOrigin()).getElementOfDescriptor();
    }

    @Nullable
    public GeneratorResult getValue(final InternalAssignment assignment) {
        final GeneratorResult local = scope.get(assignment);
        if (local != null) {
            return local;
        }

        final InternalNode container = originContainers == null ? null : originContainers.get(assignment);
        if (container != null) {
            // Only elementOf origins are shared, and their destinations match only within an element frame.
            final ElementOfDescriptor origin = requireNonNull(originDescriptor(assignment));
            final ElementFrameStack.Frame frame = requireNonNull(context.getElementFrameStack().peek());

            // Overlapping selectors must wait for this element's own origin.
            if (origin.matchesFrame(frame)) {
                return null;
            }
            return scope.getShared(assignment, container);
        }

        for (Scope current = scope.parent; current != null; current = current.parent) {
            final GeneratorResult result = current.get(assignment);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    //@formatter:off
    @SuppressWarnings({"NullAway", "DataFlowIssue", Sonar.ANNOTATE_PARAMETER_NULLABLE})
    @VisibleForTesting
    static final class NoopAssignmentObjectStore extends AssignmentObjectStore {
        NoopAssignmentObjectStore() { super(null); }
        @Override public boolean hasNewValues() { return false; }
        @Override public void enterScope(InternalNode container) { /* no-op */ }
        @Override public void exitScope() { /* no-op */ }
        @Override public void objectCreated(InternalNode node, GeneratorResult result) { /* no-op */ }
    }
    //@formatter:on
}
