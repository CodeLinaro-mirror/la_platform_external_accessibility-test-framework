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

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResultDescriptor;
import java.util.List;
import java.util.Locale;

/** An exception class to be used for throwing exceptions with accessibility results. */
public class AccessibilityCheckException extends RuntimeException {

  private final AccessibilityCheckResultDescriptor resultDescriptor;
  private final List<? extends AccessibilityCheckResult> results;

  /** Create an instance with the default {@link AccessibilityCheckResultDescriptor} */
  public AccessibilityCheckException(List<? extends AccessibilityCheckResult> results) {
    this(results, new AccessibilityCheckResultDescriptor());
  }

  /**
   * Create an exception with results and a result descriptor to generate the message.
   *
   * @param results a list of {@link AccessibilityCheckResult}s that are associated with the
   *     failure(s) that cause this to be thrown.
   * @param resultDescriptor the {@link AccessibilityCheckResultDescriptor} used to generate the
   *     exception message.
   */
  public AccessibilityCheckException(
      List<? extends AccessibilityCheckResult> results,
      AccessibilityCheckResultDescriptor resultDescriptor) {
    checkArgument(
        results != null && !results.isEmpty(),
        "AccessibilityCheckException requires at least 1 result");
    this.results = results;
    this.resultDescriptor = checkNotNull(resultDescriptor);
  }

  /** Creates a wrapper exception with the given cause, sharing its results and resultDescriptor. */
  public AccessibilityCheckException(AccessibilityCheckException cause) {
    super(cause);
    this.results = cause.getResults();
    this.resultDescriptor = cause.resultDescriptor;
    checkArgument(
        results != null && !results.isEmpty(),
        "AccessibilityCheckException requires at least 1 result");
  }

  /**
   * @return the list of results associated with this instance
   */
  public List<? extends AccessibilityCheckResult> getResults() {
    return results;
  }

  @Override
  public String getMessage() {
    List<? extends AccessibilityCheckResult> results = getResults();
    // Lump all result messages into one string to be the exception message
    StringBuilder exceptionMessage = new StringBuilder();
    // TODO(b/149504787): allow for developers to set their own Locale, and use that instead of
    // Locale.US below, regardless of what Locale they're testing on.
    String resultCountMessage =
        (results.size() == 1)
            ? "There was 1 accessibility result:\n"
            : String.format(Locale.US, "There were %d accessibility results:\n", results.size());
    exceptionMessage.append(resultCountMessage);
    for (int i = 0; i < results.size(); i++) {
      if (i > 0) {
        exceptionMessage.append(",\n");
      }
      exceptionMessage.append(resultDescriptor.describeResult(results.get(i)));
    }
    return exceptionMessage.toString();
  }
}
