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
package org.instancio.internal;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.instancio.exception.InstancioApiException;
import org.instancio.exception.InstancioException;
import org.instancio.exception.InstancioTerminatingException;
import org.instancio.exception.UnusedSelectorException;
import org.instancio.internal.context.ModelContext;
import org.instancio.settings.Keys;
import org.instancio.settings.Settings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ErrorHandlerTest {

    private static final String[] SUBMIT_BUG_REPORT_MESSAGE = {
            "Instancio encountered an error.",
            "Please submit a bug report including the stacktrace:",
            "https://github.com/instancio/instancio/issues"
    };

    private static final String EXCEPTION_MSG = "Test exception";
    private static final InstancioException INSTANCIO_EXCEPTION = new InstancioException(EXCEPTION_MSG);
    private static final InstancioException INSTANCIO_API_EXCEPTION = new InstancioApiException(EXCEPTION_MSG);
    private static final RuntimeException RUNTIME_EXCEPTION = new RuntimeException(EXCEPTION_MSG);

    @Nested
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    class FailOnErrorDisabled {

        private static ErrorHandler createErrorHandler() {
            return new ErrorHandler(
                    ModelContext.builder(String.class)
                            .withSetting(Keys.FAIL_ON_ERROR, false)
                            .build());
        }

        @Test
        void doesNotFailOnErrorWithSupplier() {
            assertThat(createErrorHandler().conditionalFailOnError(supplierThrowing(RUNTIME_EXCEPTION))).isEmpty();
            assertThat(createErrorHandler().conditionalFailOnError(supplierThrowing(INSTANCIO_EXCEPTION))).isEmpty();
        }

        @Test
        @DisplayName("Verify AssertionError is always propagated, even if 'fail on error' is disabled")
        void propagatesAssertionError() {
            final AssertionError error = new AssertionError();

            final Supplier<?> supplier = supplierThrowing(error);
            assertThatThrownBy(() -> createErrorHandler().conditionalFailOnError(supplier))
                    .isSameAs(error);
        }

        @ParameterizedTest
        @MethodSource("shouldPropagateExceptions")
        @DisplayName("InstancioTerminatingException is always propagated, even if 'fail on error' is disabled")
        <T extends InstancioTerminatingException> void propagatesTerminatingException(final T ex) {
            final Supplier<?> supplier = supplierThrowing(ex);
            assertThatThrownBy(() -> createErrorHandler().conditionalFailOnError(supplier))
                    .isSameAs(ex);
        }

        private Stream<Arguments> shouldPropagateExceptions() {
            return Stream.of(
                    Arguments.of(INSTANCIO_API_EXCEPTION),
                    Arguments.of(new InstancioTerminatingException(EXCEPTION_MSG)),
                    Arguments.of(new UnusedSelectorException(EXCEPTION_MSG, Collections.emptyMap()))
            );
        }
    }

    @Nested
    class FailOnErrorEnabled {

        private final ErrorHandler errorHandler = new ErrorHandler(
                ModelContext.builder(String.class)
                        .withSettings(Settings.create().set(Keys.FAIL_ON_ERROR, true))
                        .build());

        @Test
        void shouldNotThrowErrorIfSupplierReturnsNull() {
            assertThat(errorHandler.conditionalFailOnError(() -> null)).isEmpty();
        }

        @Test
        @DisplayName("Verify errors are wrapped in InstancioException and include a request to submit a bug report")
        void errorShouldBeWrappedInInstancioException() {
            final Supplier<?> supplier = supplierThrowing(RUNTIME_EXCEPTION);
            assertThatThrownBy(() -> errorHandler.conditionalFailOnError(supplier))
                    .isExactlyInstanceOf(InstancioException.class)
                    .hasCause(RUNTIME_EXCEPTION)
                    .hasMessageContainingAll(SUBMIT_BUG_REPORT_MESSAGE);
        }
    }

    @Nested
    class SuppressedErrorLogging {

        private static final String SUPPRESSED_ERROR_LOGGER = "org.instancio.log.suppressed.error";

        private final Logger suppressedErrorLogger = (Logger) LoggerFactory.getLogger(SUPPRESSED_ERROR_LOGGER);
        private final Logger errorHandlerLogger = (Logger) LoggerFactory.getLogger(ErrorHandler.class);
        private final ListAppender<ILoggingEvent> suppressedErrorAppender = new ListAppender<>();
        private final ListAppender<ILoggingEvent> errorHandlerAppender = new ListAppender<>();
        private Level previousErrorHandlerLevel;

        @BeforeEach
        void setUp() {
            previousErrorHandlerLevel = errorHandlerLogger.getLevel();
            suppressedErrorAppender.start();
            errorHandlerAppender.start();
            suppressedErrorLogger.addAppender(suppressedErrorAppender);
            errorHandlerLogger.addAppender(errorHandlerAppender);
        }

        @AfterEach
        void tearDown() {
            suppressedErrorLogger.detachAppender(suppressedErrorAppender);
            errorHandlerLogger.detachAppender(errorHandlerAppender);
            suppressedErrorAppender.stop();
            errorHandlerAppender.stop();
            errorHandlerLogger.setLevel(previousErrorHandlerLevel);
        }

        @Test
        void logsMessageWithoutStackTraceAtWarnLevel() {
            errorHandlerLogger.setLevel(Level.INFO);

            final ErrorHandler errorHandler = new ErrorHandler(
                    ModelContext.builder(String.class)
                            .withSetting(Keys.FAIL_ON_ERROR, false)
                            .build());

            assertThat(errorHandler.conditionalFailOnError(supplierThrowing(RUNTIME_EXCEPTION))).isEmpty();

            assertThat(errorHandlerAppender.list).isEmpty();
            assertThat(suppressedErrorAppender.list).hasSize(1);

            final ILoggingEvent event = suppressedErrorAppender.list.get(0);
            assertThat(event.getLevel()).isEqualTo(Level.WARN);
            assertThat(event.getThrowableProxy()).isNull();
            assertThat(event.getFormattedMessage())
                    .contains("Suppressed error because Keys.FAIL_ON_ERROR (fail.on.error) is disabled.")
                    .contains(RUNTIME_EXCEPTION.getClass().getName() + ": " + EXCEPTION_MSG);
        }

        @Test
        void logsStackTraceAtTraceLevel() {
            errorHandlerLogger.setLevel(Level.TRACE);

            final ErrorHandler errorHandler = new ErrorHandler(
                    ModelContext.builder(String.class)
                            .withSetting(Keys.FAIL_ON_ERROR, false)
                            .build());

            assertThat(errorHandler.conditionalFailOnError(supplierThrowing(RUNTIME_EXCEPTION))).isEmpty();

            assertThat(suppressedErrorAppender.list).isEmpty();
            assertThat(errorHandlerAppender.list).hasSize(1);

            final ILoggingEvent event = errorHandlerAppender.list.get(0);
            assertThat(event.getLevel()).isEqualTo(Level.TRACE);
            assertThat(event.getThrowableProxy()).isNotNull();
            assertThat(event.getThrowableProxy().getClassName()).isEqualTo(RuntimeException.class.getName());
            assertThat(event.getThrowableProxy().getMessage()).isEqualTo(EXCEPTION_MSG);
        }
    }

    private static Supplier<?> supplierThrowing(final RuntimeException ex) {
        return () -> {
            throw ex;
        };
    }

    private static Supplier<?> supplierThrowing(final Error e) {
        return () -> {
            throw e;
        };
    }
}

