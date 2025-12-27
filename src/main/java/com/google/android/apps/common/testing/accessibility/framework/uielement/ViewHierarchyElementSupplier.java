package com.google.android.apps.common.testing.accessibility.framework.uielement;

import org.checkerframework.checker.nullness.qual.Nullable;

/** Provides a ViewHierarchyElement, typically for matching on Views or AccessibilityNodeInfos. */
public interface ViewHierarchyElementSupplier {
  /**
   * The {@link ViewHierarchyElement} within a view hierarchy to which a result refers
   *
   * @return the element associated with a result, or {@code null} if a result does not refer to a
   *     specific element within a view hierarchy.
   */
  @Nullable ViewHierarchyElement getElement();
}
