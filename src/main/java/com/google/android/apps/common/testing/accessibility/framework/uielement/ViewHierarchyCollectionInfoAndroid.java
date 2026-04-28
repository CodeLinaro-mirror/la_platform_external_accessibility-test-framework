package com.google.android.apps.common.testing.accessibility.framework.uielement;

import android.view.accessibility.AccessibilityNodeInfo.CollectionInfo;

/** Representation of {@code AccessibilityNodeInfo.CollectionInfo} in a {@code View}. */
public class ViewHierarchyCollectionInfoAndroid extends ViewHierarchyCollectionInfo {
  ViewHierarchyCollectionInfoAndroid(CollectionInfo collectionInfo) {
    super(collectionInfo.getRowCount(), collectionInfo.getColumnCount());
  }
}
