package com.google.android.apps.common.testing.accessibility.framework;


import com.google.android.apps.common.testing.accessibility.framework.replacements.Rect;
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchy;
import com.google.android.apps.common.testing.accessibility.framework.uielement.ViewHierarchyElement;
import com.google.android.apps.common.testing.accessibility.framework.utils.contrast.Color;
import com.google.common.collect.ImmutableList;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/** Utility class for detecting whether a view is obscured by another view. */
public final class ViewObscurationDetector {

  private ViewObscurationDetector() {}

  /**
   * Determines if a given text element is obscured by another view.
   *
   * @param element The text view element to check for obscuration.
   * @return {@code true} if the text element is confidently determined to be obscured by another
   *     view, and {@code false} if the obscured state cannot be determined
   * @throws IllegalArgumentException If the provided element is not a TextView instance.
   */
  public static final boolean isTextObscured(ViewHierarchyElement element) {
    // Ensure the element is a TextView
    if (!element.checkInstanceOf(ViewHierarchyElementUtils.TEXT_VIEW_CLASS_NAME)) {
      throw new IllegalArgumentException("element is not an instance of TextView");
    }

    // Ensure the element has text and character locations are available
    if (element.getTextCharacterLocations().isEmpty()) {
      return false;
    }

    // Ensure the element is not obscured by another view
    ImmutableList<ViewHierarchyElement> obscuringViews = findObscuringViews(element);
    for (ViewHierarchyElement obscuringView : obscuringViews) {
      // If the background is not fully transparent, it obscures the text
      if (isOpaque(obscuringView)) {
        return true;
      }
    }

    return false;
  }

  /**
   * Finds all {@link ViewHierarchyElement}s within the view hierarchy that are obscuring the given
   * {@link ViewHierarchyElement}.
   *
   * <p>This method checks all visible views in the same window as the provided element. A view is
   * considered obscuring if it:
   *
   * <ul>
   *   <li>Intersects with the bounds of the given element
   *   <li>Is not an ancestor of the given element
   *   <li>Is not determined to be beneath the given element in the z-order
   * </ul>
   *
   * @param targetElement The {@link ViewHierarchyElement} for which to find obscuring views.
   * @return An {@link ImmutableList} of {@link ViewHierarchyElement}s representing the obscuring
   *     views.
   */
  public static final ImmutableList<ViewHierarchyElement> findObscuringViews(
      ViewHierarchyElement targetElement) {
    ImmutableList.Builder<ViewHierarchyElement> obscuringViews = ImmutableList.builder();

    // Builds a set of all ancestor views for efficient lookup
    Set<ViewHierarchyElement> ancestorViews = new HashSet<>();
    ViewHierarchyElement currentView = targetElement;
    while (currentView != null) {
      ancestorViews.add(currentView);
      currentView = currentView.getParentView();
    }

    AccessibilityHierarchy hierarchy = targetElement.getWindow().getAccessibilityHierarchy();
    Rect targetElementBounds = targetElement.getBoundsInScreen();
    if (!targetElement.getTextCharacterLocations().isEmpty()) {
      targetElementBounds =
          ViewHierarchyElementUtils.unionRects(targetElement.getTextCharacterLocations());
    }

    // Iterates through all views in the active window
    for (ViewHierarchyElement view : hierarchy.getActiveWindow().getAllViews()) {
      // Skips views that are not visible, not intersecting, or are ancestors of the target view
      if (Objects.equals(view.isVisibleToUser(), false)
          || !Rect.intersects(targetElementBounds, view.getBoundsInScreen())
          || ancestorViews.contains(view)) {
        continue;
      }

      // Skips if the view is determined to be beneath the target view
      if (isViewBeneath(view, ancestorViews)) {
        continue;
      }

      obscuringViews.add(view);
    }

    return obscuringViews.build();
  }

  /**
   * Determines if a given {@link ViewHierarchyElement} is considered to be opaque.
   *
   * <p>A view is considered to be opaque if it has a background color with a non-zero alpha value.
   *
   * @param view The {@link ViewHierarchyElement} to check if it's opaque.
   * @return {@code true} if the view is considered to be opaque.
   */
  public static final boolean isOpaque(ViewHierarchyElement view) {
    if (view.getBackgroundDrawableColor() != null) {
      int backgroundColor = view.getBackgroundDrawableColor();
      return Color.alpha(backgroundColor) > 0;
    }
    return false;
  }

  /**
   * Determines if a given {@link ViewHierarchyElement} is considered to be drawn beneath the target
   * {@link ViewHierarchyElement}.
   *
   * @param view The {@link ViewHierarchyElement} to check if it's beneath the target view.
   * @param ancestorViews A set of all ancestor views of the target view.
   * @return {@code true} if the view is considered to be beneath the target view.
   */
  private static final boolean isViewBeneath(
      ViewHierarchyElement view, Set<ViewHierarchyElement> ancestorViews) {
    // Traverses up the view hierarchy
    ViewHierarchyElement currentView = view;
    ViewHierarchyElement parentView = view.getParentView();
    while (parentView != null) {
      if (ancestorViews.contains(parentView)) {
        int ancestorViewIndex = -1;
        int viewIndex = -1;
        for (int i = 0; i < parentView.getChildViewCount(); i++) {
          ViewHierarchyElement child = parentView.getChildView(i);
          if (child == currentView) {
            viewIndex = i;
          } else if (ancestorViews.contains(child)) {
            ancestorViewIndex = i;
          }
        }

        if (ancestorViewIndex == -1) {
          // The view is a child view of the target view, so it is not beneath the target view.
          return false;
        }

        // Compares drawing order if available
        ViewHierarchyElement textAncestorView = parentView.getChildView(ancestorViewIndex);
        if ((currentView.getDrawingOrder() != null)
            && (textAncestorView.getDrawingOrder() != null)) {
          return currentView.getDrawingOrder() < textAncestorView.getDrawingOrder();
        }

        // Compares view index as fallback
        return viewIndex < ancestorViewIndex;
      }

      // Moves up the hierarchy
      currentView = parentView;
      parentView = parentView.getParentView();
    }

    return true;
  }
}
