package com.google.android.apps.common.testing.accessibility.framework.uielement;

import android.view.accessibility.AccessibilityNodeInfo.RangeInfo;

/** Representation of {@code AccessibilityNodeInfo.RangeInfo} in a {@code View}. */
public class ViewHierarchyRangeInfoAndroid extends ViewHierarchyRangeInfo {
  ViewHierarchyRangeInfoAndroid(RangeInfo rangeInfo) {
    super(rangeInfo.getType(), rangeInfo.getMin(), rangeInfo.getMax(), rangeInfo.getCurrent());
  }
}
