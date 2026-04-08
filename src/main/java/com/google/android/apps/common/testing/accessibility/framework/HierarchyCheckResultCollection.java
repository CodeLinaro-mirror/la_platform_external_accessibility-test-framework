package com.google.android.apps.common.testing.accessibility.framework;

import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType;
import com.google.android.apps.common.testing.accessibility.framework.uielement.ViewHierarchyElement;
import java.util.ArrayList;
import java.util.List;

/** Container for collecting {@link AccessibilityHierarchyCheckResult}s. */
public final class HierarchyCheckResultCollection {
  private final List<AccessibilityHierarchyCheckResult> results = new ArrayList<>();
  private final Class<? extends AccessibilityHierarchyCheck> checkClass;

  /**
   * Creates a new collection for collecting results from the given check class.
   *
   * @param checkClass the class of the check that will produce the results
   */
  public HierarchyCheckResultCollection(Class<? extends AccessibilityHierarchyCheck> checkClass) {
    this.checkClass = checkClass;
  }

  /**
   * Adds a result to the collection.
   *
   * @param result the result to add
   */
  public void add(AccessibilityHierarchyCheckResult result) {
    results.add(result);
  }

  /**
   * Adds a result of the given type to the collection.
   *
   * @param type the type of the result
   * @param element the view hierarchy element associated with the result
   * @param resultId the result ID
   * @param metadata the result metadata
   */
  public void add(
      AccessibilityCheckResultType type,
      ViewHierarchyElement element,
      int resultId,
      ResultMetadata metadata) {
    add(new AccessibilityHierarchyCheckResult(checkClass, type, element, resultId, metadata));
  }

  /**
   * Convenience method to add an ERROR result.
   *
   * @param element the view hierarchy element associated with the result
   * @param resultId the result ID
   * @param metadata the result metadata
   */
  public void addError(ViewHierarchyElement element, int resultId, ResultMetadata metadata) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.ERROR, element, resultId, metadata));
  }

  /**
   * Convenience method to add an ERROR result with no metadata.
   *
   * @param element the view hierarchy element associated with the result
   * @param resultId the result ID
   */
  public void addError(ViewHierarchyElement element, int resultId) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.ERROR, element, resultId, null));
  }

  /**
   * Convenience method to add a WARNING result.
   *
   * @param element the view hierarchy element associated with the result
   * @param resultId the result ID
   * @param metadata the result metadata
   */
  public void addWarning(ViewHierarchyElement element, int resultId, ResultMetadata metadata) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.WARNING, element, resultId, metadata));
  }

  /**
   * Convenience method to add a WARNING result with no metadata.
   *
   * @param element the view hierarchy element associated with the result
   * @param resultId the result ID
   */
  public void addWarning(ViewHierarchyElement element, int resultId) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.WARNING, element, resultId, null));
  }

  /**
   * Convenience method to add an INFO result.
   *
   * @param element the view hierarchy element associated with the result
   * @param resultId the result ID
   * @param metadata the result metadata
   */
  public void addInfo(ViewHierarchyElement element, int resultId, ResultMetadata metadata) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.INFO, element, resultId, metadata));
  }

  /**
   * Convenience method to add an INFO result with no metadata.
   *
   * @param element the view hierarchy element associated with the result
   * @param resultId the result ID
   */
  public void addInfo(ViewHierarchyElement element, int resultId) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.INFO, element, resultId, null));
  }

  /**
   * Convenience method to add a NOT_RUN result.
   *
   * @param element the view hierarchy element associated with the result
   * @param resultId the result ID
   * @param metadata the result metadata
   */
  public void addNotRun(ViewHierarchyElement element, int resultId, ResultMetadata metadata) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.NOT_RUN, element, resultId, metadata));
  }

  /**
   * Convenience method to add a NOT_RUN result with no metadata.
   *
   * @param element the view hierarchy element associated with the result
   * @param resultId the result ID
   */
  public void addNotRun(ViewHierarchyElement element, int resultId) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.NOT_RUN, element, resultId, null));
  }

  /**
   * Convenience method to add a NOT_RUN result with no element.
   *
   * @param resultId the result ID
   * @param metadata the result metadata
   */
  public void addNotRun(int resultId, ResultMetadata metadata) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.NOT_RUN, null, resultId, metadata));
  }

  /**
   * Convenience method to add a NOT_RUN result with no element or metadata.
   *
   * @param resultId the result ID
   */
  public void addNotRun(int resultId) {
    add(
        new AccessibilityHierarchyCheckResult(
            checkClass, AccessibilityCheckResultType.NOT_RUN, null, resultId, null));
  }

  /** Returns the collected results in the order they were added. */
  public List<AccessibilityHierarchyCheckResult> getResults() {
    return results;
  }
}
