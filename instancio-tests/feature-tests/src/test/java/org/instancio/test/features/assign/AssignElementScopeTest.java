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

import org.instancio.GetMethodSelector;
import org.instancio.Instancio;
import org.instancio.TargetSelector;
import org.instancio.TypeToken;
import org.instancio.junit.InstancioExtension;
import org.instancio.test.support.pojo.assignment.AssignmentRow;
import org.instancio.test.support.pojo.record.GenericPairRecord;
import org.instancio.test.support.tags.Feature;
import org.instancio.test.support.tags.FeatureTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Assign.valueOf;
import static org.instancio.Select.elementOf;
import static org.instancio.Select.field;
import static org.instancio.Select.root;

@FeatureTag({Feature.ASSIGN, Feature.FILL, Feature.ELEMENT_OF_SELECTOR})
@ExtendWith(InstancioExtension.class)
class AssignElementScopeTest {

    private static final TypeToken<GenericPairRecord<String, String>> PAIR = new TypeToken<>() {};
    private static final GetMethodSelector<GenericPairRecord<String, String>, String> ORIGIN = GenericPairRecord::right;
    private static final GetMethodSelector<GenericPairRecord<String, String>, String> COPY = GenericPairRecord::left;

    @Test
    void fillUsesTheCurrentRowEvenWhenCopyIsDeclaredBeforeOrigin() {
        class Table {
            final List<AssignmentRow> rows = List.of(
                    new AssignmentRow("1"), new AssignmentRow("2"), new AssignmentRow("3"));
        }

        final Table table = new Table();
        Instancio.ofObject(table)
                .assign(valueOf(AssignmentRow::getOrigin).to(AssignmentRow::getCopy))
                .fill();

        assertThat(table.rows).extracting(AssignmentRow::getCopy).containsExactly("1", "2", "3");
    }

    @Test
    void fillIsolatesExistingArrayElementsAndMapEntries() {
        class Existing {
            final AssignmentRow[] array = {new AssignmentRow("1"), new AssignmentRow("2")};
            final Map<String, AssignmentRow> map = Map.of("a", new AssignmentRow("3"), "b", new AssignmentRow("4"));
        }

        final Existing existing = new Existing();

        Instancio.ofObject(existing)
                .assign(valueOf(AssignmentRow::getOrigin).to(AssignmentRow::getCopy))
                .fill();

        assertThat(existing.array).extracting(AssignmentRow::getCopy).containsExactly("1", "2");
        assertThat(existing.map).allSatisfy((key, row) -> assertThat(row.getCopy()).isEqualTo(row.getOrigin()));
    }

    @Test
    void populateElementsAndEntriesSuppliedByGenerators() {
        record Supplied(List<AssignmentRow> rows, Map<String, AssignmentRow> map) {}

        final Supplied result = Instancio.of(Supplied.class)
                .supply(field(Supplied::rows), random -> List.of(new AssignmentRow("1"), new AssignmentRow("2")))
                .supply(field(Supplied::map), random -> Map.of(
                        "a", new AssignmentRow("3"), "b", new AssignmentRow("4")))
                .assign(valueOf(AssignmentRow::getOrigin).to(AssignmentRow::getCopy))
                .create();

        assertThat(result.rows).extracting(AssignmentRow::getCopy).containsExactly("1", "2");
        assertThat(result.map).allSatisfy((key, row) -> assertThat(row.getCopy()).isEqualTo(row.getOrigin()));
    }

    @Test
    void overlappingIndicesWaitForTheLocalOriginBeforeSharingIt() {
        final List<GenericPairRecord<String, String>> pairs = Instancio.ofList(PAIR)
                .size(3)
                .set(elementOf(root()).at(0).field(ORIGIN), "first")
                .set(elementOf(root()).at(1).field(ORIGIN), "second")
                .assign(valueOf(elementOf(root()).at(0, 1).field(ORIGIN))
                        .to(elementOf(root()).at(1, 2).field(COPY)))
                .create();

        assertThat(pairs.get(1).left()).isEqualTo("second");
        assertThat(pairs.get(2).left()).isEqualTo("second");
    }

    @Test
    void elementOfWithoutAnIndexCopiesWithinEachElement() {
        assertCopiesWithinEachElement(elementOf(root()).field(ORIGIN), elementOf(root()).field(COPY));
    }

    @Test
    void separateIndexListsSelectTheSameElements() {
        assertCopiesWithinEachElement(
                elementOf(root()).at(0, 1).field(ORIGIN),
                elementOf(root()).at(0, 1).field(COPY));
    }

    @Test
    void separateExclusionsSelectTheSameElements() {
        assertCopiesWithinEachElement(
                elementOf(root()).except(2).field(ORIGIN),
                elementOf(root()).except(2).field(COPY));
    }

    @Test
    void rangeAndExplicitIndicesSelectTheSameElements() {
        assertCopiesWithinEachElement(
                elementOf(root()).range(0, 1).field(ORIGIN),
                elementOf(root()).at(0, 1).field(COPY));
    }

    private static void assertCopiesWithinEachElement(final TargetSelector origin, final TargetSelector destination) {
        final List<GenericPairRecord<String, String>> pairs = Instancio.ofList(PAIR)
                .size(2)
                .set(elementOf(root()).first().field(ORIGIN), "first")
                .set(elementOf(root()).last().field(ORIGIN), "last")
                .assign(valueOf(origin).to(destination))
                .create();

        assertThat(pairs).containsExactly(
                new GenericPairRecord<>("first", "first"),
                new GenericPairRecord<>("last", "last"));
    }
}
