package com.google.android.apps.common.testing.accessibility.framework.uielement;

import androidx.annotation.VisibleForTesting;
import com.google.android.apps.common.testing.accessibility.framework.replacements.Rect;
import com.google.android.apps.common.testing.accessibility.framework.replacements.TextUtils;
import java.util.ArrayList;
import java.util.List;

/**
 * Describes a {@link ViewHierarchyElement}.
 *
 * <p>It will try to use distinguishing attributes first, such as resource name, test tag, and text.
 * If none of those are available, it will fall back to using the element's bounds and ancestor
 * tree.
 */
public class ViewHierarchyElementDescriptor {

  private static final int MAX_ELLIPSIZE_LENGTH = 50;

  /**
   * Returns a String description of the given {@link ViewHierarchyElement}.
   *
   * @param element the {@link ViewHierarchyElement} to describe
   * @return a String description of the given {@link ViewHierarchyElement}
   */
  public String describe(ViewHierarchyElement element) {
    return getOriginString(element) + " " + getDescription(element);
  }

  private static String getOriginString(ViewHierarchyElement element) {
    ViewHierarchyElementOrigin origin = element.getOrigin();
    if (origin == null) {
      return "Unknown";
    }
    return switch (origin) {
      case COMPOSE -> "Compose";
      case FLUTTER -> "Flutter";
      case WEB -> "Web";
      case VIEW -> "View";
      case UNKNOWN -> "Unknown";
    };
  }

  /**
   * Returns a String representation of the ancestor tree for the given {@link
   * ViewHierarchyElement}.
   *
   * @param element the {@link ViewHierarchyElement} to describe
   * @return a multiline String representation of the ancestor tree
   */
  @VisibleForTesting
  public String getAncestorTree(ViewHierarchyElement element) {
    List<ViewHierarchyElement> ancestorElements = new ArrayList<>();
    ancestorElements.add(element);
    ViewHierarchyElement current = element.getParentView();
    while (current != null) {
      ancestorElements.add(current);

      // Only render the tree up to the first ancestor with an ID or tag, to save space.
      if (!getAttributes(current, /* verbose= */ false).isEmpty()) {
        break;
      }
      current = current.getParentView();
    }

    StringBuilder treeBuilder = new StringBuilder();
    for (int i = ancestorElements.size() - 1; i >= 0; i--) {
      ViewHierarchyElement ancestor = ancestorElements.get(i);
      boolean isThisElement = ancestor.equals(element);
      treeBuilder.append("+");
      for (int j = 0; j < ancestorElements.size() - 1 - i; j++) {
        treeBuilder.append("-");
      }
      if (isThisElement) {
        treeBuilder.append(">");
      }
      treeBuilder.append(" ").append(getSimpleName(ancestor));
      if (isThisElement) {
        treeBuilder.append(" (This Element)\n");
      } else {
        treeBuilder.append("\n|\n");
      }
    }

    return treeBuilder.toString();
  }

  private String getDescription(ViewHierarchyElement element) {
    List<String> attributes = getAttributes(element, /* verbose= */ false);
    if (attributes.isEmpty()) {
      // If there's no ID or tag, show them as much info as possible, including the ancestor tree.
      attributes = getAttributes(element, /* verbose= */ true);
    }
    return getNameWithAttributes(element, attributes);
  }

  private String getSimpleName(ViewHierarchyElement element) {
    return getNameWithAttributes(element, getAttributes(element, /* verbose= */ false));
  }

  private String getNameWithAttributes(ViewHierarchyElement element, List<String> attributes) {
    String className =
        element.getClassName() == null ? "Unknown" : element.getClassName().toString();

    if (!attributes.isEmpty()) {
      return className + "[" + TextUtils.join("\n  ", attributes) + "]";
    }

    return className + "[?]";
  }

  /**
   * Returns a list of attributes for the given {@link ViewHierarchyElement}.
   *
   * @param element the {@link ViewHierarchyElement} to describe
   * @param verbose if true, includes verbose attributes (text fields, bounds, ancestor tree). If
   *     false, only includes definitive attributes that can uniquely identify the element (id or
   *     test tag)
   * @return a list of attributes for the given {@link ViewHierarchyElement}
   */
  private List<String> getAttributes(ViewHierarchyElement element, boolean verbose) {
    List<String> attributes = new ArrayList<>();
    String resourceName = element.getResourceName();
    if (!TextUtils.isEmpty(resourceName)) {
      attributes.add("with id: " + resourceName);
      return attributes;
    }

    CharSequence testTag = element.getTestTag();
    if (!TextUtils.isEmpty(testTag)) {
      attributes.add("with testTag: \"" + testTag + "\"");
      return attributes;
    }

    if (!verbose) {
      return attributes;
    }

    CharSequence text = element.getText();
    if (!TextUtils.isEmpty(text)) {
      attributes.add("with text: \"" + ellipsizeEnd(text) + "\"");
    }
    CharSequence hint = element.getHintText();
    if (!TextUtils.isEmpty(hint)) {
      attributes.add("with hint: \"" + ellipsizeEnd(hint) + "\"");
    }
    CharSequence contentDescription = element.getContentDescription();
    if (!TextUtils.isEmpty(contentDescription)) {
      attributes.add("with contentDescription: \"" + ellipsizeEnd(contentDescription) + "\"");
    }

    Rect bounds = element.getBoundsInScreen();
    if (!bounds.isEmpty()) {
      attributes.add("with bounds: " + bounds.toShortString());
    }

    // Always show the ancestor tree if there's no ID.
    String ancestorTree = "with ancestors:\n" + getAncestorTree(element);
    attributes.add(ancestorTree);

    return attributes;
  }

  private static CharSequence ellipsizeEnd(CharSequence text) {
    if (text.length() > MAX_ELLIPSIZE_LENGTH) {
      return text.subSequence(0, MAX_ELLIPSIZE_LENGTH - 3) + "...";
    }
    return text;
  }
}
