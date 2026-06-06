package com.google.android.apps.common.testing.accessibility.framework.uielement;

import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.uielement.proto.AccessibilityHierarchyProtos.RangeInfoProto;
import java.util.Objects;

/** Representation of {@code AccessibilityNodeInfo.RangeInfo} for accessibility checking. */
public class ViewHierarchyRangeInfo {
  private final int type;
  private final float min;
  private final float max;
  private final float current;

  protected ViewHierarchyRangeInfo(int type, float min, float max, float current) {
    this.type = type;
    this.min = min;
    this.max = max;
    this.current = current;
  }

  ViewHierarchyRangeInfo(RangeInfoProto proto) {
    this(proto.getType(), proto.getMin(), proto.getMax(), proto.getCurrent());
  }

  RangeInfoProto toProto() {
    return RangeInfoProto.newBuilder()
        .setType(type)
        .setMin(min)
        .setMax(max)
        .setCurrent(current)
        .build();
  }

  @Override
  public boolean equals(@Nullable Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof ViewHierarchyRangeInfo)) {
      return false;
    }
    ViewHierarchyRangeInfo that = (ViewHierarchyRangeInfo) o;
    return type == that.type
        && Float.compare(min, that.min) == 0
        && Float.compare(max, that.max) == 0
        && Float.compare(current, that.current) == 0;
  }

  @Override
  public int hashCode() {
    return Objects.hash(type, min, max, current);
  }

  /**
   * Returns the type of the range info.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo.RangeInfo#getType()
   */
  public int getType() {
    return type;
  }

  /**
   * Returns the minimum value of the range info.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo.RangeInfo#getMin()
   */
  public float getMin() {
    return min;
  }

  /**
   * Returns the maximum value of the range info.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo.RangeInfo#getMax()
   */
  public float getMax() {
    return max;
  }

  /**
   * Returns the current value of the range info.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo.RangeInfo#getCurrent()
   */
  public float getCurrent() {
    return current;
  }
}
