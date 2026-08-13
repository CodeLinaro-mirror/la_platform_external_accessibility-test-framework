/*
 * Copyright (C) 2015 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package com.google.android.apps.common.testing.accessibility.framework.integrations.common;

import static com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType.ERROR;
import static com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType.INFO;
import static com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType.WARNING;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableList.toImmutableList;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.StrictMode;
import androidx.annotation.VisibleForTesting;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResultDescriptor;
import com.google.android.apps.common.testing.accessibility.framework.Parameters;
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchy;
import com.google.android.apps.common.testing.accessibility.framework.utils.contrast.BitmapImage;
import com.google.common.collect.ImmutableList;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import org.hamcrest.Matcher;
import org.jspecify.annotations.Nullable;

/**
 * A configurable executor for obtaining AccessibilityCheckResults for a given element type (E).
 * Clients can call {@link #checkAndReturnResults(Object, Parameters)} to run all of the checks with
 * the options specified in this object.
 *
 * @param <E> the type of element to check. Typically View or AccessibilityNodeInfo
 * @param <C> the subtype of AccessibilityCheckResult that will be returned
 * @param <S> the type of the extending class (self-referential, for the setter-chaining magic)
 */
public abstract class AccessibilityValidatorBase<
    E, C extends AccessibilityCheckResult, S extends AccessibilityValidatorBase<E, C, S>> {

  protected final List<AccessibilityCheckResultsListener<C>> checkListeners = new ArrayList<>();
  protected AccessibilityCheckPreset preset = AccessibilityCheckPreset.LATEST;

  protected @Nullable Function<E, @Nullable Bitmap> screenshotCapturer;
  protected int screenshotsCaptured = 0;

  protected boolean runChecksFromRootView = false;

  protected @Nullable AccessibilityCheckResultType throwExceptionFor = ERROR;
  protected AccessibilityCheckResultDescriptor resultDescriptor =
      new AccessibilityCheckResultDescriptor();
  private Supplier<@Nullable Matcher<? super C>> suppressingMatcherSupplier = () -> null;
  protected Parameters parameters = new Parameters();

  /**
   * Runs accessibility checks with default parameters. The default parameters can be set using
   * {@link #setParameters(Parameters)}.
   *
   * @param element the element to check
   */
  public void check(E element) {
    check(element, parameters);
  }

  /**
   * Runs accessibility checks.
   *
   * @param element the element to check
   * @param parameters supplemental input data and preferences
   */
  public void check(E element, Parameters parameters) {
    // Disk read permission is required because some ATF checks read string resources from files.
    StrictMode.ThreadPolicy originalPolicy = StrictMode.allowThreadDiskReads();
    try {
      List<C> unused = checkAndReturnResults(element, parameters);
    } finally {
      StrictMode.setThreadPolicy(originalPolicy);
    }
  }

  /**
   * Runs accessibility checks with default parameters and returns the list of results. If the
   * result is not needed, call {@link #check(E)} instead. The default parameters can be set using
   * {@link #setParameters(Parameters)}.
   *
   * @param element the element to check
   * @return a list of the results of the checks
   */
  public List<C> checkAndReturnResults(E element) {
    return checkAndReturnResults(element, parameters);
  }

  /**
   * Runs accessibility checks on a element hierarchy
   *
   * <ol>
   *   <li>Calls {@link AccessibilityCheckResultsListener#onResults} for any registered listeners.
   *   <li>Throws an {@link AccessibilityViewCheckException} containing all severe results,
   *       depending on the value of {@link #throwExceptionFor}.
   * </ol>
   *
   * @param element the element to check
   * @return a list of the results of the checks
   */
  protected List<C> checkAndReturnResults(E element, Parameters parameters) {
    checkNotNull(element);
    checkNotNull(parameters);

    if (screenshotCapturer != null) {
      Bitmap screenshot = screenshotCapturer.apply(element);
      if (screenshot != null) {
        parameters = addScreenshotToParameters(parameters, screenshot);
      }
    }

    E elementToCheck = runChecksFromRootView ? determineRoot(element) : element;
    AccessibilityCheckResults<C> checkResults = runAccessibilityChecks(elementToCheck, parameters);
    return processResults(
        getContext(element),
        checkResults.results(),
        checkNotNull(checkResults.hierarchy()),
        parameters);
  }

  /**
   * Adds a screenshot to the given parameters and increments the screenshot counter.
   *
   * @param parameters the parameters to add the screenshot to
   * @param screenshot the screenshot to add
   * @return the copy of parameters with the screenshot added
   */
  protected Parameters addScreenshotToParameters(Parameters parameters, Bitmap screenshot) {
    try {
      parameters = parameters.clone();
    } catch (CloneNotSupportedException e) {
      throw new RuntimeException("Could not clone parameters", e);
    }

    parameters.putScreenCapture(new BitmapImage(screenshot));
    screenshotsCaptured++;

    return parameters;
  }

  /**
   * Processes the results of the accessibility checks.
   *
   * <ol>
   *   <li>Suppresses results that match the {@link #getSuppressingResultMatcher()}.
   *   <li>Calls {@link AccessibilityCheckResultsListener#onResults} for any registered listeners.
   *   <li>Throws an {@link AccessibilityViewCheckException} containing all severe results,
   *       depending on the value of {@link #throwExceptionFor}.
   * </ol>
   *
   * @return The same values as in {@code results}, except that any result that matches {@link
   *     #getSuppressingResultMatcher()} will be replaced with a copy whose type is SUPPRESSED.
   */
  public List<C> processResults(
      Context context, List<C> results, AccessibilityHierarchy hierarchy, Parameters parameters) {
    List<C> processedResults = suppressMatchingResults(results, getSuppressingResultMatcher());
    for (AccessibilityCheckResultsListener<C> checkListener : checkListeners) {
      checkListener.onResults(
          new AccessibilityCheckResults<>(context, processedResults, hierarchy, parameters));
    }

    ImmutableList<AccessibilityCheckResult> severeResults =
        processedResults.stream().filter(this::isSevere).collect(toImmutableList());
    if (!severeResults.isEmpty()) {
      throw new AccessibilityCheckException(severeResults, resultDescriptor);
    }

    return processedResults;
  }

  /**
   * Runs accessibility checks on an element hierarchy
   *
   * @param element the element to check
   * @param parameters supplemental input data and preferences
   * @return the results of the evaluation of checks and the hierarchy that was checked
   */
  protected abstract AccessibilityCheckResults<C> runAccessibilityChecks(
      E element, Parameters parameters);

  /**
   * @return the topmost ancestor (root) of the given element
   */
  protected abstract E determineRoot(E element);

  /**
   * Returns a copy of the given element, but with the AccessibilityCheckResultType changed to
   * SUPPRESSED.
   */
  protected abstract C getSuppressedResultCopy(C element);

  /**
   * @return the context of the given element
   */

  protected abstract Context getContext(E element);

  /** Returns this object, for setter-chaining while preserving the subclass's type */
  protected abstract S getThis();

  /**
   * Specify the set of checks to be run. The default is {link AccessibilityCheckPreset.LATEST}.
   *
   * @param preset The preset specifying the group of checks to run.
   * @return this
   */
  @CanIgnoreReturnValue
  public S setCheckPreset(AccessibilityCheckPreset preset) {
    this.preset = preset;
    return getThis();
  }

  /**
   * @param runChecksFromRootView {@code true} to check all views in the hierarchy, {@code false} to
   *     check only views in the hierarchy rooted at the passed in view. Default: {@code false}
   * @return this
   */
  @CanIgnoreReturnValue
  public S setRunChecksFromRootView(boolean runChecksFromRootView) {
    this.runChecksFromRootView = runChecksFromRootView;
    return getThis();
  }

  /**
   * Specifies a preference for whether screenshots should be captured. When enabled, a screenshot
   * will be captured each time {@link #check(E)} is called, and the screenshot will be provided to
   * the ATF checks. This allows more through testing by some checks - for example, in heavyweight
   * contrast checking - but incurs additional overhead.
   *
   * <p>Default: {@code true}
   *
   * @return this
   */
  @CanIgnoreReturnValue
  public S setScreenshotCapturer(@Nullable Function<E, @Nullable Bitmap> capture) {
    screenshotCapturer = capture;
    return getThis();
  }

  /**
   * Specifies a matcher for results that should be suppressed. Any result that matches the matcher
   * will not throw an error; it will instead emit a result of type {@code SUPPRESSED}.
   *
   * @param resultMatcherSupplier Supplies the matcher. This allows accessibility test rules to
   *     provide per-test suppressions dynamically using composition.
   */
  @CanIgnoreReturnValue
  public S setSuppressingResultMatcherSupplier(
      Supplier<@Nullable Matcher<? super C>> resultMatcherSupplier) {
    suppressingMatcherSupplier = resultMatcherSupplier;

    return getThis();
  }

  public @Nullable Matcher<? super C> getSuppressingResultMatcher() {
    return suppressingMatcherSupplier.get();
  }

  /**
   * Specifies the types of results that should produce a thrown exception.
   *
   * <ul>
   *   If the value is:
   *   <li>{@link AccessibilityCheckResultType#ERROR}, an exception will be thrown for any ERROR
   *   <li>{@link AccessibilityCheckResultType#WARNING}, an exception will be thrown for any ERROR
   *       or WARNING
   *   <li>{@link AccessibilityCheckResultType#INFO}, an exception will be thrown for any ERROR,
   *       WARNING or INFO
   *   <li>{@code null}, no exception will be thrown
   * </ul>
   *
   * The default is {@code ERROR}.
   *
   * @return this
   */
  @CanIgnoreReturnValue
  public S setThrowExceptionFor(@Nullable AccessibilityCheckResultType throwFor) {
    checkArgument(
        (throwFor == ERROR)
            || (throwFor == AccessibilityCheckResultType.WARNING)
            || (throwFor == AccessibilityCheckResultType.INFO)
            || (throwFor == null),
        "Argument was %s but expected ERROR, WARNING, INFO or null.",
        throwFor);
    throwExceptionFor = throwFor;
    return getThis();
  }

  /**
   * Sets the {@link AccessibilityCheckResultDescriptor} that is used to convert results to readable
   * messages in exceptions and logcat statements.
   *
   * @return this
   */
  @CanIgnoreReturnValue
  public S setResultDescriptor(AccessibilityCheckResultDescriptor resultDescriptor) {
    this.resultDescriptor = checkNotNull(resultDescriptor);
    return getThis();
  }

  /**
   * Adds a listener to receive all {@link AccessibilityCheckResult}s after suppression. Listeners
   * will be called in the order they are added and before any {@link AccessibilityCheckException}
   * would be thrown.
   *
   * @return this
   */
  @CanIgnoreReturnValue
  public S addCheckResultsListener(AccessibilityCheckResultsListener<C> listener) {
    checkNotNull(listener);
    checkListeners.add(listener);
    return getThis();
  }

  /**
   * Sets preferences to used by when evaluating checks unless explicitly provided by argument.
   *
   * @return this
   */
  @CanIgnoreReturnValue
  public S setParameters(Parameters parameters) {
    this.parameters = parameters;
    return getThis();
  }

  /** Returns the number of times that this instance has captured a screenshot. */
  @VisibleForTesting
  public int getScreenshotsCaptured() {
    return screenshotsCaptured;
  }

  /**
   * Returns a copy of the list where any result that matches the given matcher is replaced by a
   * copy of the result with the type set to {@code SUPPRESSED}. Does not suppress results of type
   * {@code NOT_RUN}.
   *
   * @param results a list of {@code AccessibilityCheckResult}s to be matched against
   * @param matcher a Matcher that determines whether a given {@code AccessibilityCheckResult}
   *     should be suppressed
   */
  @VisibleForTesting
  public List<C> suppressMatchingResults(List<C> results, @Nullable Matcher<? super C> matcher) {
    if (matcher == null) {
      return results;
    }

    return results.stream()
        .map(
            result ->
                matcher.matches(result)
                        && !result.getType().equals(AccessibilityCheckResultType.NOT_RUN)
                    ? getSuppressedResultCopy(result)
                    : result)
        .collect(toImmutableList());
  }

  /** Returns {@code true} iff there is any result that is not of type {@code NOT_RUN}. */
  protected static <T extends AccessibilityCheckResult> boolean hasRunResult(List<T> results) {
    for (T result : results) {
      if (result.getType() != AccessibilityCheckResultType.NOT_RUN) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns true if the result should cause an exception to be thrown, depending upon the value of
   * {@link #throwExceptionFor}.
   */
  private boolean isSevere(C result) {
    if (throwExceptionFor != null) {
      switch (throwExceptionFor) {
        case ERROR -> {
          return result.getType() == ERROR;
        }
        case WARNING -> {
          return result.getType() == ERROR || result.getType() == WARNING;
        }
        case INFO -> {
          return result.getType() == ERROR
              || result.getType() == WARNING
              || result.getType() == INFO;
        }
        default -> {}
      }
    }
    return false;
  }

  /**
   * A container for the results of an evaluation of a set of accessibility checks.
   *
   * @param context the context of the elements that were checked
   * @param results results from the evaluation of checks. This may include results whose {@code
   *     getType} returns {@code NOT_RUN} or {@code SUPPRESSED} if a suppressing result matcher was
   *     specified.
   * @param hierarchy the hierarchy of the element, or null if no checks were run.
   * @param parameters the parameters used when evaluating the checks.
   */
  public static record AccessibilityCheckResults<C extends AccessibilityCheckResult>(

      Context context,
      List<C> results,
      @Nullable AccessibilityHierarchy hierarchy,
      Parameters parameters) {}

  /** Interface for receiving callbacks when results have been obtained. */
  public interface AccessibilityCheckResultsListener<C extends AccessibilityCheckResult> {
    void onResults(AccessibilityCheckResults<C> checkResults);
  }
}
