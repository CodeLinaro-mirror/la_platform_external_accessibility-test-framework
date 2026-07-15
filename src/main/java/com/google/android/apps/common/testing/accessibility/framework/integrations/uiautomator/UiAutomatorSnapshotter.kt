/*
 * Copyright (C) 2026 Google Inc.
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
package com.google.android.apps.common.testing.accessibility.framework.integrations.uiautomator

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchyAndroid
import java.util.Objects
import java.util.function.Function

/**
 * The result of waiting for a stable UI.
 *
 * @property hierarchy The hierarchy that was determined to be stable.
 * @property screenshot The screenshot taken once the UI was stable, or null if no screenshot was
 *   taken.
 * @property isTimeout Whether the wait for stable timed out. If true, the UI might have never been
 *   stable.
 */
data class Snapshot(
  val hierarchy: AccessibilityHierarchyAndroid,
  val screenshot: Bitmap?,
  val isTimeout: Boolean,
)

/**
 * Captures a stable snapshot of the UI hierarchy and screenshot using UiAutomator.
 *
 * It polls the UI until successive captures of the accessibility node hierarchy and screenshot
 * remain unchanged (stable) for a configured interval, ensuring animations and window transitions
 * have settled.
 *
 * If the UI is never found to be stable within the configured timeout, the last captured state is
 * returned with an indication that the wait timed out.
 *
 * If [waitUntilStableTimeoutMs] is set to 0 or less, the UI is not waited on for stability, and the
 * first captured state is returned immediately.
 *
 * @property context The target context containing the elements.
 * @property waitUntilStableTimeoutMs The maximum timeout in milliseconds to wait for the UI to
 *   become stable.
 * @property stableIntervalMs The minimum interval in milliseconds that the UI must be stable.
 * @property screenshotProvider The provider to capture screenshots.
 */
internal class UiAutomatorSnapshotter
@JvmOverloads
constructor(
  private val context: Context,
  var waitUntilStableTimeoutMs: Long,
  // Most animations are ~300ms, so this should be more than enough time to wait after one
  // finishes.
  private val stableIntervalMs: Long = 300L,
  private val screenshotProvider: () -> (Bitmap?) = {
    UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).takeScreenshot()
      ?: throw IllegalStateException("Failed to take screenshot")
  },
) : Function<AccessibilityNodeInfo, Snapshot> {

  // Screenshots will be captured using UiAutomation's captureDisplay(), which doesn't have the
  // rate limit of AccessibilityService's screenshot API.
  private val pollIntervalMs: Long = 50L

  override fun apply(node: AccessibilityNodeInfo): Snapshot {
    return waitForStable(
      screenshotProvider,
      {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
          // Purge stale in-memory ANIs so we could get latest view hierarchy via IPC to check
          InstrumentationRegistry.getInstrumentation().uiAutomation.clearCache()
        }
        node.refresh()
        // This builder creates a default WindowHierarchyElementAndroid to represent the window
        // rooted at `node`. This will be the value returned by `getActiveWindow()` in the
        // resulting hierarchy. It may not represent the app's real "active window".
        AccessibilityHierarchyAndroid.newBuilder(node, context).build()
      },
    )
  }

  private fun waitForStable(
    screenshotProvider: () -> (Bitmap?),
    hierarchyProvider: () -> (AccessibilityHierarchyAndroid),
  ): Snapshot {
    var baselineScreenshot = screenshotProvider()
    var baselineHierarchy = hierarchyProvider()

    if (waitUntilStableTimeoutMs <= 0) {
      Log.d(TAG, "Captured UI without waiting for stability.")
      return Snapshot(
        hierarchy = baselineHierarchy,
        screenshot = baselineScreenshot,
        isTimeout = false,
      )
    }

    // Setting up states pre-iterations
    val endTimeMs = SystemClock.uptimeMillis() + waitUntilStableTimeoutMs
    var stableSinceMs = SystemClock.uptimeMillis()

    // Wait for the UI to become stable.
    while (SystemClock.uptimeMillis() < endTimeMs) {
      if (SystemClock.uptimeMillis() - stableSinceMs >= stableIntervalMs) {
        Log.d(TAG, "UI was stable for ${stableIntervalMs}ms.")
        return Snapshot(baselineHierarchy, baselineScreenshot, isTimeout = false)
      }

      SystemClock.sleep(pollIntervalMs)

      // Acquire another state and see if it's changed.
      val currentScreenshot = screenshotProvider()
      val currentHierarchy = hierarchyProvider()

      if (
        !(stableHierarchy(baselineHierarchy, currentHierarchy) &&
          areBitmapsSame(baselineScreenshot, currentScreenshot))
      ) {
        // UI changed so move the baseline to the current state.
        stableSinceMs = SystemClock.uptimeMillis()
        baselineHierarchy = currentHierarchy
        baselineScreenshot = currentScreenshot
      }
    }

    Log.d(TAG, "Timeout while waiting for stable UI.")
    return Snapshot(
      hierarchy = baselineHierarchy,
      screenshot = baselineScreenshot,
      isTimeout = true,
    )
  }

  /** See if two bitmaps are either the same or both null. */
  private fun areBitmapsSame(b1: Bitmap?, b2: Bitmap?): Boolean {
    if (b1 == null || b2 == null) {
      return b1 == b2
    }
    return b1.sameAs(b2)
  }

  /** See if two consecutively captured hierarchies appear to indicate a stable UI. */
  private fun stableHierarchy(
    h1: AccessibilityHierarchyAndroid,
    h2: AccessibilityHierarchyAndroid,
  ): Boolean {
    if (h1 === h2) {
      return true
    }

    // See if what these hierarchies consider the active window is the same. This does not
    // necessarily mean that the app's active window or other windows are unchanged.
    val window1 = h1.activeWindow
    val window2 = h2.activeWindow
    if (window1 == null || window2 == null) {
      return window1 == window2
    }

    return Objects.equals(window1.rootView, window2.rootView)
  }

  companion object {
    private const val TAG = "UiAutomatorSnapshotter"
  }
}
