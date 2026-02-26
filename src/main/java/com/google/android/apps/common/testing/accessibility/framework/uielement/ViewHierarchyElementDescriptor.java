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

      // Only render the tree up to the first ancestor with a resource name, to save space.
      if (!TextUtils.isEmpty(current.getResourceName())) {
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
    List<String> attributes = getInterestingAttributes(element);
    if (attributes.isEmpty()) {
      Rect bounds = element.getBoundsInScreen();
      if (!bounds.isEmpty()) {
        attributes.add("with bounds: " + bounds.toShortString());
      }

      // If no other attributes worked, just show the ancestor tree as a last resort.
      String ancestorTree = "with ancestors:\n" + getAncestorTree(element);
      attributes.add(ancestorTree);
    }
    return getNameWithAttributes(element, attributes);
  }

  private String getSimpleName(ViewHierarchyElement element) {
    return getNameWithAttributes(element, getInterestingAttributes(element));
  }

  private String getNameWithAttributes(ViewHierarchyElement element, List<String> attributes) {
    String className =
        element.getClassName() == null ? "Unknown" : element.getClassName().toString();

    if (!attributes.isEmpty()) {
      return className + "[" + TextUtils.join(" ", attributes) + "]";
    }

    return className + "[?]";
  }

  private List<String> getInterestingAttributes(ViewHierarchyElement element) {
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

    CharSequence text = element.getText();
    if (!TextUtils.isEmpty(text)) {
      attributes.add("with text: \"" + ellipsizeEnd(text) + "\"");
      return attributes;
    }
    CharSequence hint = element.getHintText();
    if (!TextUtils.isEmpty(hint)) {
      attributes.add("with hint: \"" + ellipsizeEnd(hint) + "\"");
      return attributes;
    }
    CharSequence contentDescription = element.getContentDescription();
    if (!TextUtils.isEmpty(contentDescription)) {
      attributes.add("with contentDescription: \"" + ellipsizeEnd(contentDescription) + "\"");
      return attributes;
    }

    return attributes;
  }

  private static CharSequence ellipsizeEnd(CharSequence text) {
    if (text.length() > MAX_ELLIPSIZE_LENGTH) {
      return text.subSequence(0, MAX_ELLIPSIZE_LENGTH - 3) + "...";
    }
    return text;
  }
}
