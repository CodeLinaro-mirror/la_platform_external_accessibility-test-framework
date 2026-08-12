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
package com.google.android.apps.common.testing.accessibility.framework.integrations.espresso;

import static com.google.common.base.Preconditions.checkNotNull;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.StrictMode;
import android.util.Log;
import android.view.View;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPresetAndroid;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResultUtils;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityViewCheckResult;
import com.google.android.apps.common.testing.accessibility.framework.Parameters;
import com.google.android.apps.common.testing.accessibility.framework.ViewChecker;
import com.google.android.apps.common.testing.accessibility.framework.integrations.common.AccessibilityCheckException;
import com.google.android.apps.common.testing.accessibility.framework.integrations.common.AccessibilityValidatorBase;
import com.google.android.apps.common.testing.accessibility.framework.integrations.common.AccessibilityValidatorBase.AccessibilityCheckResults;
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchy;
import com.google.android.apps.common.testing.accessibility.framework.utils.contrast.BitmapImage;
import com.google.android.apps.common.testing.accessibility.framework.utils.contrast.Image;
import com.google.common.collect.ImmutableList;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.hamcrest.Matcher;
import org.jspecify.annotations.Nullable;

/**
 * A configurable executor for the {@link AccessibilityViewHierarchyCheck}s designed for use with
 * Espresso or Robolectric tests. Clients can call {@link #checkAndReturnResults} on a {@link View}
 * to run all of the checks with the options specified in this object.
 */
@SuppressWarnings("InlineFormatString")
public final class AccessibilityValidator
    extends AccessibilityValidatorBase<View, AccessibilityViewCheckResult, AccessibilityValidator> {

  private static final String TAG = "AccessibilityValidator";

  @VisibleForTesting Screenshotter screenshotter = new Screenshotter();

  private static final ViewChecker viewChecker =
      new ViewChecker().setObtainCharacterLocations(true);

  private final List<CheckResultsListener<AccessibilityViewCheckResult>> checkResultsListeners =
      new ArrayList<>();

  public AccessibilityValidator() {
    super();
    setCaptureScreenshots(true);
    addCheckResultsListener(
        results -> {
          postProcessResults(
              Collections.unmodifiableList(results.results()),
              results.parameters().getScreenCapture());
        });
  }

  /**
   * Runs accessibility checks with default parameters and returns the list of results. If the
   * result is not needed, call {@link #check(View)} instead. The default parameters can be set
   * using {@link #setParameters(Parameters)}.
   *
   * @param view the {@link View} to check
   * @return an immutable list of the resulting {@link AccessibilityViewCheckResult}s
   */
  @Override
  public final List<AccessibilityViewCheckResult> checkAndReturnResults(View view) {
    return checkAndReturnResults(view, parameters);
  }

  @Override
  protected List<AccessibilityViewCheckResult> checkAndReturnResults(
      View element, Parameters parameters) {
    checkNotNull(element);
    checkNotNull(parameters);

    try {
      return super.checkAndReturnResults(element, parameters);
    } catch (AccessibilityCheckException e) {
      // For backwards-compatibility, we have to re-throw as the AccessibilityViewCheckException,
      // since many existing tests check for that type explicitly.
      throw new AccessibilityViewCheckException(e);
    }
  }

  @Override
  protected View determineRoot(View view) {
    return view.getRootView();
  }

  @Override
  protected AccessibilityValidator getThis() {
    return this;
  }

  @Override
  protected AccessibilityViewCheckResult getSuppressedResultCopy(
      AccessibilityViewCheckResult element) {
    return element.getSuppressedResultCopy();
  }

  @Override
  protected Context getContext(View element) {
    return element.getContext();
  }

  // This is a workaround for the "Missing members" error from go/java-import-deps-checking.
  // See
  // https://yaqs.corp.google.com/eng/q/9044911404062081024?ved=0CAAQ0qAKahcKEwiwrpTV0vKQAxUAAAAAHQAAAAAQGA
  @SuppressWarnings("RedundantOverride")
  @Override
  public void check(View element) {
    super.check(element);
  }

  // This is a workaround for the "Missing members" error from go/java-import-deps-checking.
  // See
  // https://yaqs.corp.google.com/eng/q/9044911404062081024?ved=0CAAQ0qAKahcKEwiwrpTV0vKQAxUAAAAAHQAAAAAQGA
  @SuppressWarnings("RedundantOverride")
  @Override
  @CanIgnoreReturnValue
  public AccessibilityValidator setRunChecksFromRootView(boolean runChecksFromRootView) {
    return super.setRunChecksFromRootView(runChecksFromRootView);
  }

  /**
   * Specifies a preference for whether screenshots should be captured. When enabled, a screenshot
   * will be captured each time {@link #checkAndReturnResults} is called, and the screenshot will be
   * provided to the ATF checks. This allows more through testing by some checks - for example, in
   * heavyweight contrast checking - but incurs additional overhead.
   *
   * <p>Warning: do not use this in conjunction with {@link #setScreenshotCapturer(Function)}. They
   * may overwrite one another.
   *
   * <p>Default: {@code true}
   *
   * @return this
   */
  @CanIgnoreReturnValue
  public AccessibilityValidator setCaptureScreenshots(boolean capture) {
    Function<View, @Nullable Bitmap> capturer =
        view -> screenshotter.getScreenshot(determineRoot(view));
    setScreenshotCapturer(capture ? capturer : null);
    return this;
  }

  /**
   * Specify a preference for whether character locations of TextViews should be obtained. This
   * allows more through testing by some checks - for example, in TextSizeCheck and heavyweight
   * contrast checking.
   *
   * @param obtainCharacterLocations whether character locations of TextViews should be obtained.
   */
  @CanIgnoreReturnValue
  public AccessibilityValidator setObtainCharacterLocations(boolean obtainCharacterLocations) {
    viewChecker.setObtainCharacterLocations(obtainCharacterLocations);
    return this;
  }

  /**
   * Indicates whether or not the {@link AccessibilityNodeInfo#setQueryFromAppProcessEnabled(View,
   * boolean)} API is used on Robolectric to gather additional hierarchy info including Compose
   * nodes. Defaults to false.
   */
  @CanIgnoreReturnValue
  public AccessibilityValidator setQueryFromAppProcessOnRobolectric(
      boolean queryFromAppProcessOnRobolectric) {
    viewChecker.setQueryFromAppProcessOnRobolectric(queryFromAppProcessOnRobolectric);
    return this;
  }

  /**
   * Suppresses all results that match the given matcher. Suppressed results will not be included in
   * any logs or cause any {@code Exception} to be thrown
   *
   * @param resultMatcher a matcher that specifies result to be suppressed. If {@code null}, then
   *     any previously set matcher will be removed and the default behavior will be restored.
   * @return this
   */
  @CanIgnoreReturnValue
  public AccessibilityValidator setSuppressingResultMatcher(
      @Nullable Matcher<? super AccessibilityViewCheckResult> resultMatcher) {
    setSuppressingResultMatcherSupplier(() -> resultMatcher);
    return this;
  }

  /**
   * @param throwExceptionForErrors {@code true} to throw an {@code Exception} when there is at
   *     least one error result, {@code false} to just log the error results to logcat. Default:
   *     {@code true}
   * @return this
   * @deprecated Use {@link #setThrowExceptionFor}
   */
  @CanIgnoreReturnValue
  @Deprecated
  public AccessibilityValidator setThrowExceptionForErrors(boolean throwExceptionForErrors) {
    return setThrowExceptionFor(
        throwExceptionForErrors ? AccessibilityCheckResultType.ERROR : null);
  }

  /**
   * Adds a listener to receive all {@link AccessibilityViewCheckResult}s after suppression.
   * Listeners will be called in the order they are added and before any {@link
   * AccessibilityViewCheckException} would be thrown.
   *
   * @return this
   */
  @CanIgnoreReturnValue
  public AccessibilityValidator addCheckListener(AccessibilityCheckListener listener) {
    checkNotNull(listener);
    addCheckResultsListener(results -> listener.onResults(results.context(), results.results()));
    return getThis();
  }

  /**
   * Adds a listener to receive a callback after checks have been evaluated. Listeners will be
   * called in the order they are added and before any {@link AccessibilityViewCheckException} would
   * be thrown.
   *
   * @return this
   */
  @CanIgnoreReturnValue
  public AccessibilityValidator addCheckListener(
      CheckResultsListener<AccessibilityViewCheckResult> listener) {
    checkResultsListeners.add(listener);
    return getThis();
  }


  /**
   * Runs accessibility checks on a {@code View} hierarchy
   *
   * @param view the {@link View} to check
   * @return a list of the results of the checks
   */
  @Override
  protected AccessibilityCheckResults<AccessibilityViewCheckResult> runAccessibilityChecks(
      View view, Parameters parameters) {
    if ((parameters.getSaveViewImages() == null) && !Objects.equals(saveViewImages, false)) {
      parameters.setSaveViewImages(true);
    }

    ImmutableList<AccessibilityViewCheckResult> results =
        viewChecker.runViewChecksOnView(
            AccessibilityCheckPresetAndroid.getViewChecksForPreset(preset), view, parameters);
    return new AccessibilityCheckResults<>(
        view.getContext(), results, viewChecker.getLastAccessibilityHierarchy(), parameters);
  }

  private static boolean isRobolectric() {
    return Objects.equals(Build.FINGERPRINT, "robolectric");
  }


  /**
   * Reports the given check results. Any result matching {@link #getSuppressingResultMatcher()} is
   * replaced with a copy whose type is set to SUPPRESSED.
   *
   * <ol>
   *   <li>Calls {@link CheckResultsListener#onResults} for any registered listeners.
   *   <li>Results of type {@code INFO}, {@code WARNING} and {@code ERROR} will be logged to logcat.
   * </ol>
   *
   * @param screenshot screenshot image, if one was captured
   */
  private void postProcessResults(
      List<AccessibilityViewCheckResult> processedResults, @Nullable Image screenshot) {
    List<AccessibilityViewCheckResult> infos =
        AccessibilityCheckResultUtils.getResultsForType(
            processedResults, AccessibilityCheckResultType.INFO);
    List<AccessibilityViewCheckResult> warnings =
        AccessibilityCheckResultUtils.getResultsForType(
            processedResults, AccessibilityCheckResultType.WARNING);
    List<AccessibilityViewCheckResult> errors =
        AccessibilityCheckResultUtils.getResultsForType(
            processedResults, AccessibilityCheckResultType.ERROR);

    String screenshotPath = null;
    String hierarchyPath = null;
    CheckResultsCallback<AccessibilityViewCheckResult> checkResultsCallback =
        CheckResultsCallback.<AccessibilityViewCheckResult>builder()
            .setAccessibilityCheckResults(ImmutableList.copyOf(processedResults))
            .setScreenshotPath(screenshotPath)
            .setHierarchyPath(hierarchyPath)
            .build();
    for (CheckResultsListener<AccessibilityViewCheckResult> checkResultsListener :
        checkResultsListeners) {
      checkResultsListener.onResults(checkResultsCallback);
    }

    for (AccessibilityViewCheckResult result : infos) {
      Log.i(TAG, describeResult(result));
    }
    for (AccessibilityViewCheckResult result : warnings) {
      Log.w(TAG, describeResult(result));
    }
    for (AccessibilityViewCheckResult result : errors) {
      Log.w(TAG, describeResult(result));
    }
  }

  private String describeResult(AccessibilityViewCheckResult result) {
    return resultDescriptor.describeResult(result);
  }

  /** Interface for receiving callbacks when results have been obtained. */
  public interface AccessibilityCheckListener {
    /**
     * @param results results from the evaluation of checks. This may include results whose {@code
     *     getType} returns {@code NOT_RUN} or {@code SUPPRESSED} if a suppressing result matcher
     *     was specified.
     */
    void onResults(Context context, List<? extends AccessibilityViewCheckResult> results);
  }

  /** Interface to receive a callback after checks have been evaluated. */
  public static interface CheckResultsListener<C extends AccessibilityCheckResult> {
    void onResults(CheckResultsCallback<C> callback);
  }

}
