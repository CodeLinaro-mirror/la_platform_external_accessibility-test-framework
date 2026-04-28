package com.google.android.apps.common.testing.accessibility.framework.uielement;

import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.replacements.TextUtils;
import com.google.android.apps.common.testing.accessibility.framework.uielement.proto.AccessibilityHierarchyProtos.ViewHierarchyActionProto;

/**
 * Representation of {@code AccessibilityNodeInfo.AccessibilityAction} in a {@code View}.
 *
 * <p>The action exists within {@code ViewHierarchyElement} and it is one-to-one map from {@code
 * AccessibilityAction}.
 */
public class ViewHierarchyAction {
  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_FOCUS}
   */
  public static final int ACTION_FOCUS_ID = 1;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_CLICK}
   */
  public static final int ACTION_CLICK_ID = 1 << 4;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_LONG_CLICK}
   */
  public static final int ACTION_LONG_CLICK_ID = 1 << 5;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_DISMISS}
   */
  public static final int ACTION_DISMISS_ID = 1 << 20;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_SCROLL_FORWARD}
   */
  public static final int ACTION_SCROLL_FORWARD_ID = 1 << 12;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_SCROLL_BACKWARD}
   */
  public static final int ACTION_SCROLL_BACKWARD_ID = 1 << 13;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_SCROLL_UP}
   */
  public static final int ACTION_SCROLL_UP_ID = 0x01020038;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_SCROLL_LEFT}
   */
  public static final int ACTION_SCROLL_LEFT_ID = 0x01020039;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_SCROLL_DOWN}
   */
  public static final int ACTION_SCROLL_DOWN_ID = 0x0102003a;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_SCROLL_RIGHT}
   */
  public static final int ACTION_SCROLL_RIGHT_ID = 0x0102003b;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_CONTEXT_CLICK}
   */
  public static final int ACTION_CONTEXT_CLICK_ID = 16908348;

  /**
   * The id for {@link
   * android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction#ACTION_SET_PROGRESS}
   */
  public static final int ACTION_SET_PROGRESS_ID = 0x0102003d;

  /** Returns the symbolic name associated with {@code actionId}. */
  public static String getSymbolicNameForActionId(int actionId) {
    return switch (actionId) {
      case ACTION_FOCUS_ID -> "ACTION_FOCUS";
      case ACTION_CLICK_ID -> "ACTION_CLICK";
      case ACTION_LONG_CLICK_ID -> "ACTION_LONG_CLICK";
      case ACTION_CONTEXT_CLICK_ID -> "ACTION_CONTEXT_CLICK";
      case ACTION_DISMISS_ID -> "ACTION_DISMISS";
      case ACTION_SCROLL_FORWARD_ID -> "ACTION_SCROLL_FORWARD";
      case ACTION_SCROLL_BACKWARD_ID -> "ACTION_SCROLL_BACKWARD";
      case ACTION_SCROLL_UP_ID -> "ACTION_SCROLL_UP";
      case ACTION_SCROLL_LEFT_ID -> "ACTION_SCROLL_LEFT";
      case ACTION_SCROLL_DOWN_ID -> "ACTION_SCROLL_DOWN";
      case ACTION_SCROLL_RIGHT_ID -> "ACTION_SCROLL_RIGHT";
      case ACTION_SET_PROGRESS_ID -> "ACTION_SET_PROGRESS";
      default -> "ACTION_UNKNOWN";
    };
  }

  private final int actionId;
  @Nullable private final CharSequence actionLabel;

  protected ViewHierarchyAction(int actionId, @Nullable CharSequence actionLabel) {
    this.actionId = actionId;
    this.actionLabel = actionLabel;
  }

  ViewHierarchyAction(ViewHierarchyActionProto proto) {
    this.actionId = proto.getActionId();
    this.actionLabel = proto.hasActionLabel() ? proto.getActionLabel() : null;
  }

  /**
   * Returns the action Id. Action Id will be one of the actions that are listed in {@code
   * AccessibilityNodeInfo}.
   */
  public int getActionId() {
    return actionId;
  }

  /** Returns the label of the corresponding action id. */
  @Nullable CharSequence getActionLabel() {
    return actionLabel;
  }

  ViewHierarchyActionProto toProto() {
    ViewHierarchyActionProto.Builder builder =
        ViewHierarchyActionProto.newBuilder().setActionId(actionId);
    if (!TextUtils.isEmpty(actionLabel)) {
      builder.setActionLabel(actionLabel.toString());
    }
    return builder.build();
  }
}
