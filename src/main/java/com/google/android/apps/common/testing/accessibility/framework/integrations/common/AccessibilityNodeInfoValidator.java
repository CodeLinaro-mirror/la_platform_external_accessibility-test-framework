/*
 * Copyright (C) 2025 Google Inc.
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

import static android.view.accessibility.AccessibilityNodeInfo.FLAG_PREFETCH_ANCESTORS;
import static java.util.stream.Collectors.toCollection;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Build.VERSION;
import android.os.Build.VERSION_CODES;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckPreset;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityHierarchyCheck;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityHierarchyCheckResult;
import com.google.android.apps.common.testing.accessibility.framework.Parameters;
import com.google.android.apps.common.testing.accessibility.framework.integrations.common.AccessibilityValidatorBase.AccessibilityCheckResults;
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchyAndroid;
import com.google.android.apps.common.testing.accessibility.framework.uielement.ViewHierarchyElement;
import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.List;

/** A validator for performing accessibility checks on an {@link AccessibilityNodeInfo}. */
public class AccessibilityNodeInfoValidator
    extends AccessibilityValidatorBase<
        AccessibilityNodeInfo, AccessibilityHierarchyCheckResult, AccessibilityNodeInfoValidator> {

  private final Context context;

  /**
   * @param context of the app that owns the {@link AccessibilityNodeInfo} elements being checked
   */
  public AccessibilityNodeInfoValidator(Context context) {
    this.context = context;
  }

  @Override
  protected AccessibilityCheckResults<AccessibilityHierarchyCheckResult> runAccessibilityChecks(
      AccessibilityNodeInfo element, Parameters parameters) {

    ViewHierarchyElement scopeElement = null;
    AccessibilityHierarchyAndroid hierarchy =
        AccessibilityHierarchyAndroid.newBuilder(element, context).build();
    return runAccessibilityChecks(scopeElement, hierarchy, parameters);
  }

  /**
   * Runs accessibility checks on the given hierarchy, optionally using the provided screenshot.
   *
   * @param scopeElement indicates the subtree of the hierarchy to run the checks on, or {@code
   *     null} to check the entire hierarchy
   * @param hierarchy the pre-built accessibility hierarchy
   * @param screenshot the screenshot matching the hierarchy representation, or {@code null} if no
   *     screenshot is available
   * @return the results of the evaluation of the accessibility checks
   */
  public AccessibilityCheckResults<AccessibilityHierarchyCheckResult> runAccessibilityChecks(
      @Nullable ViewHierarchyElement scopeElement,
      AccessibilityHierarchyAndroid hierarchy,
      @Nullable Bitmap screenshot) {
    Parameters parameters = this.parameters;
    if (screenshot != null) {
      parameters = addScreenshotToParameters(parameters, screenshot);
    }
    return runAccessibilityChecks(scopeElement, hierarchy, parameters);
  }

  private AccessibilityCheckResults<AccessibilityHierarchyCheckResult> runAccessibilityChecks(
      @Nullable ViewHierarchyElement scopeElement,
      AccessibilityHierarchyAndroid hierarchy,
      Parameters parameters) {
    ImmutableSet<AccessibilityHierarchyCheck> checks =
        AccessibilityCheckPreset.getAccessibilityHierarchyChecksForPreset(preset);
    List<AccessibilityHierarchyCheckResult> results =
        checks.stream()
            .flatMap(
                check -> check.runCheckOnHierarchy(hierarchy, scopeElement, parameters).stream())
            .collect(toCollection(ArrayList::new));
    return new AccessibilityCheckResults<>(context, results, hierarchy, parameters);
  }

  @Override
  protected AccessibilityNodeInfo determineRoot(AccessibilityNodeInfo element) {
    // Seems cleaner to use element.getWindow().getRoot(), but sometimes window is null in tests.
    AccessibilityNodeInfo parent;
    if (VERSION.SDK_INT >= VERSION_CODES.TIRAMISU) {
      parent = element.getParent(FLAG_PREFETCH_ANCESTORS);
    } else {
      parent = element.getParent();
    }
    AccessibilityNodeInfo root = element;
    for (AccessibilityNodeInfo p = parent; p != null; p = p.getParent()) {
      root = p;
    }
    return root;
  }

  @Override
  protected AccessibilityHierarchyCheckResult getSuppressedResultCopy(
      AccessibilityHierarchyCheckResult element) {
    return element.getSuppressedResultCopy();
  }

  @Override
  protected Context getContext(AccessibilityNodeInfo unusedElement) {
    return context;
  }

  @Override
  protected AccessibilityNodeInfoValidator getThis() {
    return this;
  }
}
