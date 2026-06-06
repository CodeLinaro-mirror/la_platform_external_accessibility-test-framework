package com.google.android.apps.common.testing.accessibility.framework.uielement;

import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.uielement.proto.AccessibilityHierarchyProtos.CollectionInfoProto;
import java.util.Objects;

/**
 * Representation of {@code AccessibilityNodeInfo.CollectionInfo} in a {@code View}.
 *
 * <p>The collection info exists within {@code ViewHierarchyElement} and it is a map of select
 * fields from {@code AccessibilityNodeInfo.CollectionInfo}.
 */
public class ViewHierarchyCollectionInfo {
  private final int rowCount;
  private final int columnCount;

  protected ViewHierarchyCollectionInfo(int rowCount, int columnCount) {
    this.rowCount = rowCount;
    this.columnCount = columnCount;
  }

  ViewHierarchyCollectionInfo(CollectionInfoProto proto) {
    this.rowCount = proto.getRowCount();
    this.columnCount = proto.getColumnCount();
  }

  CollectionInfoProto toProto() {
    return CollectionInfoProto.newBuilder()
        .setRowCount(rowCount)
        .setColumnCount(columnCount)
        .build();
  }

  /** Returns the collection's row count. */
  public int getRowCount() {
    return rowCount;
  }

  /** Returns the collection's column count. */
  public int getColumnCount() {
    return columnCount;
  }

  @Override
  public boolean equals(@Nullable Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof ViewHierarchyCollectionInfo)) {
      return false;
    }
    ViewHierarchyCollectionInfo that = (ViewHierarchyCollectionInfo) o;
    return rowCount == that.rowCount && columnCount == that.columnCount;
  }

  @Override
  public int hashCode() {
    return Objects.hash(rowCount, columnCount);
  }
}
