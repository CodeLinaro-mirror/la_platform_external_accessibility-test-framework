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
import android.os.Build.VERSION
import android.os.Build.VERSION_CODES
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.FLAG_PREFETCH_ANCESTORS
import android.view.accessibility.AccessibilityWindowInfo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchyAndroid
import com.google.android.apps.common.testing.accessibility.framework.uielement.ViewHierarchyElement
import com.google.common.collect.HashBiMap
import java.util.Objects
import java.util.function.Function

/**
 * The result of waiting for a stable UI.
 *
 * @property hierarchy The hierarchy that was determined to be stable.
 * @property scopeElement The ViewHierarchyElement corresponding to the node passed into
 *   [UiAutomatorSnapshotter#apply], or null if no node was passed in. It is used to limit the scope
 *   of the accessibility checks to a subtree of the accessibility hierarchy.
 * @property screenshot The screenshot taken once the UI was stable, or null if no screenshot was
 *   taken.
 * @property isTimeout Whether the wait for stable timed out. If true, the UI might have never been
 *   stable.
 */
data class Snapshot(
  val hierarchy: AccessibilityHierarchyAndroid,
  val scopeElement: ViewHierarchyElement?,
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
 * If the AccessibilityNodeInfo passed to [apply] is not null, it is used to limit the scope of the
 * accessibility checks to a subtree of the accessibility hierarchy and the corresponding
 * ViewHierarchyElement is included in the returned [Snapshot].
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
  private val activeWindowProvider: () -> AccessibilityWindowInfo? = {
    InstrumentationRegistry.getInstrumentation().uiAutomation.windows.firstOrNull { it.isActive }
  },
) : Function<AccessibilityNodeInfo?, Snapshot> {

  // Screenshots will be captured using UiAutomation's captureDisplay(), which doesn't have the
  // rate limit of AccessibilityService's screenshot API.
  private val pollIntervalMs: Long = 50L

  override fun apply(scopeNode: AccessibilityNodeInfo?): Snapshot {
    val hierarchyProvider: () -> (Pair<AccessibilityHierarchyAndroid?, ViewHierarchyElement?>) = {
      if (VERSION.SDK_INT >= VERSION_CODES.UPSIDE_DOWN_CAKE) {
        // Purge stale in-memory ANIs so we could get latest view hierarchy via IPC to check
        InstrumentationRegistry.getInstrumentation().uiAutomation.clearCache()
      }
      val root = getRoot(scopeNode)
      if (root == null) {
        Pair(null, null)
      } else {
        root.refresh()
        buildHierarchy(root, scopeNode)
      }
    }

    return waitForStable(screenshotProvider, hierarchyProvider)
  }

  /**
   * Builds an AccessibilityHierarchyAndroid for the given root.
   *
   * If a non-null `scopeNode` is provided, the result will also include the ViewHierarchyElement in
   * the hierarchy corresponding to `scopeNode`. This can be use to limit the scope of the
   * accessibility checks to a subtree of the view hierarchy.
   */
  private fun buildHierarchy(
    root: AccessibilityNodeInfo,
    scopeNode: AccessibilityNodeInfo?,
  ): Pair<AccessibilityHierarchyAndroid, ViewHierarchyElement?> {
    val originMap = scopeNode?.let { HashBiMap.create<Long, AccessibilityNodeInfo>() }
    val hierarchy =
      AccessibilityHierarchyAndroid.newBuilder(root, context)
        .apply { originMap?.let { setNodeInfoOriginMap(it) } }
        .build()
    val element = originMap?.inverse()?.get(scopeNode)?.let(hierarchy::getViewById)

    return hierarchy to element
  }

  private fun getRoot(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? =
    if (node != null) {
      getRootFromNode(node)
    } else {
      getRootFromActiveWindow()
    }

  /** Returns the root of the tree containing the given node. */
  private fun getRootFromNode(node: AccessibilityNodeInfo): AccessibilityNodeInfo =
    generateSequence(node) {
        if (VERSION.SDK_INT >= VERSION_CODES.TIRAMISU) {
          it.getParent(FLAG_PREFETCH_ANCESTORS)
        } else {
          it.parent
        }
      }
      .last()

  /** Returns the root of the active window if there is one. */
  private fun getRootFromActiveWindow(): AccessibilityNodeInfo? = activeWindowProvider()?.root

  private fun waitForStable(
    screenshotProvider: () -> (Bitmap?),
    hierarchyProvider: () -> (Pair<AccessibilityHierarchyAndroid?, ViewHierarchyElement?>),
  ): Snapshot {
    var baselineScreenshot = screenshotProvider()
    var (baselineHierarchy, baselineScopeElement) = hierarchyProvider()

    if (waitUntilStableTimeoutMs <= 0) {
      Log.d(TAG, "Captured UI without waiting for stability.")
      if (baselineHierarchy == null) {
        throw IllegalStateException("Failed to capture hierarchy")
      }
      return Snapshot(
        hierarchy = baselineHierarchy,
        scopeElement = baselineScopeElement,
        screenshot = baselineScreenshot,
        isTimeout = false,
      )
    }

    // Setting up states pre-iterations
    val endTimeMs = SystemClock.uptimeMillis() + waitUntilStableTimeoutMs
    var stableSinceMs: Long? =
      if (baselineHierarchy != null) {
        SystemClock.uptimeMillis()
      } else {
        null
      }

    // Wait for the UI to become stable.
    while (SystemClock.uptimeMillis() < endTimeMs) {
      if (stableSinceMs != null && SystemClock.uptimeMillis() - stableSinceMs >= stableIntervalMs) {
        Log.d(TAG, "UI was stable for ${stableIntervalMs}ms.")
        return Snapshot(
          hierarchy = baselineHierarchy!!,
          scopeElement = baselineScopeElement,
          screenshot = baselineScreenshot,
          isTimeout = false,
        )
      }

      SystemClock.sleep(pollIntervalMs)

      // Acquire another state and see if it's changed.
      val currentScreenshot = screenshotProvider()
      val (currentHierarchy, currentScopeElement) = hierarchyProvider()

      if (currentHierarchy == null) {
        currentScreenshot?.recycle()
        if (baselineHierarchy != null) {
          // Active window/hierarchy disappeared; reset baseline and stability timer
          stableSinceMs = null
          baselineHierarchy = null
          baselineScopeElement = null
          baselineScreenshot?.recycle()
          baselineScreenshot = null
        }
      } else if (
        baselineHierarchy == null ||
          !(stableHierarchy(baselineHierarchy, currentHierarchy) &&
            areBitmapsSame(baselineScreenshot, currentScreenshot))
      ) {
        // UI changed or newly appeared; update the baseline and reset the stability timer.
        stableSinceMs = SystemClock.uptimeMillis()
        baselineHierarchy = currentHierarchy
        baselineScopeElement = currentScopeElement
        baselineScreenshot?.recycle()
        baselineScreenshot = currentScreenshot
      } else {
        // UI is stable; recycle current screenshot since baseline is retained
        currentScreenshot?.recycle()
      }
    }

    Log.w(TAG, "Timeout while waiting for stable UI.")
    if (baselineHierarchy == null) {
      throw IllegalStateException("Timeout while waiting to capture a hierarchy")
    }
    return Snapshot(
      hierarchy = baselineHierarchy,
      scopeElement = baselineScopeElement,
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
