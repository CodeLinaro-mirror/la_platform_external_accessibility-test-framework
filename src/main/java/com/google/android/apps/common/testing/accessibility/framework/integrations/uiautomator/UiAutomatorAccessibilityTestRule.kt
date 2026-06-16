/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.google.android.apps.common.testing.accessibility.framework.integrations.uiautomator

import android.graphics.Bitmap
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.VisibleForTesting
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleCallback
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiAccessibilityValidator
import androidx.test.uiautomator.UiDevice
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityHierarchyCheckResult
import com.google.android.apps.common.testing.accessibility.framework.integrations.common.AccessibilityCheckException
import com.google.android.apps.common.testing.accessibility.framework.integrations.common.AccessibilityNodeInfoValidator
import com.google.android.apps.common.testing.accessibility.framework.integrations.common.Suppressor
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchyAndroid
import com.google.errorprone.annotations.CanIgnoreReturnValue
import java.util.function.Consumer
import java.util.function.Predicate
import org.junit.rules.ExternalResource
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * Enables accessibility checks for UiAutomator tests using Accessibility Test Framework. The checks
 * will run automatically on every test action like click(), swipe() etc. You can also run them
 * manually at a time of your choosing with [runChecks()].
 *
 * @property checkOnPaused If true, accessibility checks may be evaluated from the top active window
 *   when an Activity transitions to PAUSED. In a test using ActivityScenario or something similar,
 *   this may evaluate the UI at the end of the test before tear down occurs.
 * @property runA11yCheckAfterTest If true, accessibility checks will be evaluated from the top
 *   active window after the test method completes.
 * @property deferCheckExceptions If true, accessibility check exceptions will be collected and
 *   thrown after the test completes. Otherwise, exceptions will be thrown immediately when they
 *   occur.
 * @property waitUntilStableTimeoutMs The timeout in milliseconds to wait for the UI to become
 *   stable (e.g. for animations to complete). If 0, the screenshot will be taken immediately
 *   without waiting for the UI to become stable.
 * @property T The subtype of [UiAutomatorAccessibilityTestRule] that is being used, for fluent
 *   chaining of the configuration methods.
 */
// TODO: b/500797221 - Make this a concrete class suitable for 3P use.
abstract class UiAutomatorAccessibilityTestRule<T : UiAutomatorAccessibilityTestRule<T>>
constructor(
  val checkOnPaused: Boolean,
  val runA11yCheckAfterTest: Boolean,
  val deferCheckExceptions: Boolean,
  waitUntilStableTimeoutMs: Long,
) : ExternalResource() {
  /**
   * If you want to suppress certain results, either modify this one or call
   * [configureSuppressions].
   */
  val suppressor = Suppressor<AccessibilityHierarchyCheckResult>()

  private val uiAutomatorSnapshotter =
    UiAutomatorSnapshotter(
      InstrumentationRegistry.getInstrumentation().targetContext,
      waitUntilStableTimeoutMs,
    )

  /**
   * If you want to customize Parameters, suppressions, etc, either modify this one or call
   * [configureValidator].
   */
  val validator: AccessibilityNodeInfoValidator =
    AccessibilityNodeInfoValidator(InstrumentationRegistry.getInstrumentation().targetContext)
      // TODO: b/469080565 - Use preset default once MatchingTextCheck has been promoted to LATEST.
      .setCheckPreset(AccessibilityCheckPreset.PRERELEASE)
      .setSuppressingResultMatcherSupplier(suppressor::getMatcher)
      .setScreenshotCapturer {
        UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).takeScreenshot()
      }

  private val collectedResults: MutableSet<AccessibilityCheckResult> = mutableSetOf()
  private var _isCheckingEnabled: Boolean = true
  private val beforeListeners: MutableList<Consumer<Description>> = mutableListOf()

  /**
   * When set to `false`, all accessibility checking will be disabled, even if there are explicit
   * calls to [runChecks()]. Use this to disable checks for certain tests where accessibility
   * checking is problematic such as during benchmark tests.
   *
   * Do not use this property to disable tests that have real failing checks. Instead, use
   * [AccessibilityNodeInfoValidator#suppressingResultMatcher].
   *
   * This can be set at any time during a test and is thread-safe.
   */
  var isCheckingEnabled: Boolean
    get() = synchronized(this) { _isCheckingEnabled }
    set(value) =
      synchronized(this) {
        _isCheckingEnabled = value
        if (!value) {
          Log.w(TAG, "Accessibility checks disabled!")
        }
      }

  private val uiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
  private val validatorCheck: UiAccessibilityValidator = UiAccessibilityValidator { node ->
    runChecks(node)
  }

  @SuppressWarnings(
    "method.invocation.invalid"
  ) // Initialization will finish before runActivityChecks is called.
  private val activityLifecycleCallback: ActivityLifecycleCallback =
    ActivityLifecycleCallback { _, stage ->
      if (!isCheckingEnabled) return@ActivityLifecycleCallback

      if (stage == Stage.PAUSED) {
        runChecks()
      }
    }

  override fun apply(base: Statement, description: Description): Statement {
    suppressor.clearTestSpecificSuppressingResultMatcher()

    for (listener in beforeListeners) {
      listener.accept(description)
    }
    return super.apply(base, description)
  }

  override fun before() {
    super.before()

    Configurator.getInstance().addUiAccessibilityValidator(validatorCheck)

    if (checkOnPaused) {
      ActivityLifecycleMonitorRegistry.getInstance().addLifecycleCallback(activityLifecycleCallback)
    }
  }

  override fun after() {
    try {
      if (runA11yCheckAfterTest && isCheckingEnabled) {
        runChecks()
      }
    } finally {
      Configurator.getInstance().removeUiAccessibilityValidator(validatorCheck)

      if (checkOnPaused) {
        ActivityLifecycleMonitorRegistry.getInstance()
          .removeLifecycleCallback(activityLifecycleCallback)
      }

      try {
        if (collectedResults.isNotEmpty()) {
          val exception = AccessibilityCheckException(collectedResults.toList())
          collectedResults.clear()
          throw exception
        }
      } finally {
        super.after()
      }
    }
  }

  /**
   * Returns the subtype of [UiAutomatorAccessibilityTestRule] that is being used. This is used for
   * fluent chaining of the configuration methods.
   */
  protected abstract fun getThis(): T

  /**
   * Runs the a11y checks on the current window's a11y tree, for explicit verification at specific
   * points of a test.
   *
   * @throws IllegalStateException if there is no root window.
   */
  fun runChecks() {
    if (!isCheckingEnabled) return

    return runChecks(
      uiDevice.windowRoots.firstOrNull() ?: throw IllegalStateException("No root window found")
    )
  }

  /**
   * Runs the a11y checks on the given a11y tree, for explicit verification at specific points of a
   * test.
   *
   * @param node The point at which to start checks.
   */
  fun runChecks(node: AccessibilityNodeInfo) {
    if (!isCheckingEnabled) return

    val root = generateSequence(node) { it.parent }.last()
    val snapshot = uiAutomatorSnapshotter.apply(root)
    return runChecks(node, snapshot.hierarchy, snapshot.screenshot)
  }

  /**
   * Runs accessibility checks on the given tree hierarchy and screenshot.
   *
   * @param node The accessibility node info corresponding to the root of the hierarchy to validate.
   * @param hierarchy The pre-built accessibility hierarchy.
   * @param screenshot The screenshot of the UI, or null if no screenshot was captured.
   * @throws AccessibilityCheckException if validation fails and [deferCheckExceptions] is false.
   */
  private fun runChecks(
    node: AccessibilityNodeInfo,
    hierarchy: AccessibilityHierarchyAndroid,
    screenshot: Bitmap?,
  ) {
    try {
      val checkResults = validator.runAccessibilityChecks(node, hierarchy, screenshot)
      val unused: List<AccessibilityHierarchyCheckResult> =
        validator.processResults(
          checkResults.element,
          checkResults.results(),
          checkNotNull(checkResults.hierarchy()),
          checkResults.parameters,
        )
    } catch (e: AccessibilityCheckException) {
      if (deferCheckExceptions) {
        collectedResults.addAll(e.results)
      } else {
        throw e
      }
    }
  }

  /**
   * Fluent method for accessing the [validator] in a one-liner during initialization.
   *
   * This avoids any race conditions that might arise by trying to alter the validator in a
   * `@Before` setup method.
   *
   * @param onConfigure called with [validator] for easy altering of its options
   * @return this
   */
  @CanIgnoreReturnValue
  fun configureValidator(onConfigure: Consumer<AccessibilityNodeInfoValidator>): T {
    onConfigure.accept(validator)
    return getThis()
  }

  /**
   * Fluent method for adding suppressions in a one-liner during initialization.
   *
   * This avoids any race conditions that might arise by trying to alter the suppressor in a
   * `@Before` setup method.
   *
   * @param onConfigure called with [suppressor] for easy altering of its options
   * @return this
   */
  @CanIgnoreReturnValue
  fun configureSuppressions(
    onConfigure: Consumer<Suppressor<AccessibilityHierarchyCheckResult>>
  ): T {
    onConfigure.accept(suppressor)
    return getThis()
  }

  /**
   * Disables all checks based on some predicate on the test description, like the test class name
   * or test method name.
   *
   * This is a way to configure the rule per-test or per-test-class if needed, for instance to
   * disable checks for a performance test.
   *
   * For example:
   * ```kotlin
   * @RunWith(AndroidJUnit4::class)
   * class ExampleTest {
   *   @Rule
   *   val a11yRule = UiAutomatorAccessibilityTestRule().disableChecksIf {
   *     it.methodName?.contains("performance")
   *   }
   *   ...
   * }
   * ```
   *
   * Note: if disableChecksIf() is called multiple times (e.g. by chaining calls or by subclasses),
   * the checks will be disabled if *any* of the predicates return true.
   *
   * @param predicate The predicate to test against the test [Description]. If true, all checks will
   *   be disabled. This might be run at arbitrary times, so it must be idempotent.
   * @see isCheckingEnabled
   */
  fun disableChecksIf(predicate: Predicate<Description>): T {
    return addOnBeforeListener { description ->
      // Chaining calls gives precedent to any listeners that have already disabled it.
      if (!isCheckingEnabled) return@addOnBeforeListener
      isCheckingEnabled = !predicate.test(description)
    }
  }

  /**
   * Adds a listener to be called before each test begins.
   *
   * This is a way to configure the rule per-test or per-test class if needed, for instance to
   * disable checks for a specific test, like a performance test.
   *
   * For example:
   * ```kotlin
   * @RunWith(AndroidJUnit4::class)
   * class ExampleTest {
   *   @Rule
   *   val a11yRule = UiAutomatorAccessibilityTestRule().addOnBeforeListener { description ->
   *     // Disable screenshots on performance tests
   *     if (description.methodName?.contains("performance")) {
   *       a11yRule.validator.screenshotCapturer = null
   *     }
   *   }
   *   ...
   * }
   * ```
   *
   * @param listener The listener to be called during [before()].
   * @return this
   */
  @CanIgnoreReturnValue
  fun addOnBeforeListener(listener: Consumer<Description>): T {
    beforeListeners.add(listener)
    return getThis()
  }

  /**
   * Removes a listener added with [addOnBeforeListener]
   *
   * @param listener The listener to be removed.
   * @return this
   */
  @CanIgnoreReturnValue
  fun removeOnBeforeListener(listener: Consumer<Description>): T {
    beforeListeners.remove(listener)
    return getThis()
  }

  /**
   * Sets the timeout in milliseconds to wait for the UI to become stable.
   *
   * If 0, the screenshot will be taken immediately without waiting for the UI to become stable.
   *
   * @return this
   */
  // Eliminate this method by restructuring Google3UiAutomatorAccessibilityTestRuleAndroidTest
  @VisibleForTesting
  @CanIgnoreReturnValue
  fun setWaitUntilStableTimeoutMs(timeoutMs: Long): T {
    uiAutomatorSnapshotter.waitUntilStableTimeoutMs = timeoutMs
    return getThis()
  }

  companion object {
    protected const val TAG = "UiAutomatorAccessibilityTestRule"
  }
}
