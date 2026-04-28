/*
 * Copyright (C) 2015 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */
package com.google.android.apps.common.testing.accessibility.framework.uielement;

import static com.google.common.base.Preconditions.checkNotNull;

import android.util.DisplayMetrics;
import android.view.Display;
import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.uielement.proto.AccessibilityHierarchyProtos.DisplayInfoMetricsProto;
import com.google.android.apps.common.testing.accessibility.framework.uielement.proto.AccessibilityHierarchyProtos.DisplayInfoProto;
import com.google.errorprone.annotations.Immutable;

/**
 * Representation of a {@link Display}
 *
 * <p>NOTE: Currently, this class holds only {@link MetricsAndroid}, but will likely have additional
 * fields in the future.
 */
@Immutable
public class DisplayInfoAndroid extends DisplayInfo {

  private DisplayInfoAndroid(Metrics metricsWithoutDecoration, @Nullable Metrics realMetrics) {
    super(metricsWithoutDecoration, realMetrics);
  }

  /** Returns a new builder that can build a DisplayInfoAndroid from a display. */
  static Builder newBuilder(Display display) {
    return new Builder(display);
  }

  /** Returns a new builder that can build a DisplayInfoAndroid from a proto. */
  static Builder newBuilder(DisplayInfoProto fromProto) {
    return new Builder(fromProto);
  }

  /**
   * A builder for {@link DeviceStateAndroid}; obtained using {@link DeviceStateAndroid#builder}.
   */
  static class Builder {
    @Nullable private final Metrics metricsWithoutDecoration;
    @Nullable private final Metrics realMetrics;

    Builder(Display display) {
      DisplayMetrics tempMetrics = new DisplayMetrics();

      display.getMetrics(tempMetrics);
      this.metricsWithoutDecoration = new MetricsAndroid(tempMetrics);
      tempMetrics.setToDefaults();

      display.getRealMetrics(tempMetrics);
      this.realMetrics = new MetricsAndroid(tempMetrics);
    }

    Builder(DisplayInfoProto fromProto) {
      metricsWithoutDecoration = new MetricsAndroid(fromProto.getMetricsWithoutDecoration());
      realMetrics =
          fromProto.hasRealMetrics() ? new MetricsAndroid(fromProto.getRealMetrics()) : null;
    }

    public DisplayInfoAndroid build() {
      return new DisplayInfoAndroid(checkNotNull(metricsWithoutDecoration), realMetrics);
    }
  }

  /** Representation of a {@link DisplayMetrics} */
  @Immutable
  public static class MetricsAndroid extends Metrics {
    /**
     * Derives an instance from a {@link DisplayMetrics}
     *
     * @param metrics The {@link DisplayMetrics} instance from which to construct
     */
    public MetricsAndroid(DisplayMetrics metrics) {
      super(
          metrics.density,
          metrics.scaledDensity,
          metrics.xdpi,
          metrics.ydpi,
          metrics.densityDpi,
          metrics.heightPixels,
          metrics.widthPixels);
    }

    MetricsAndroid(DisplayInfoMetricsProto fromProto) {
      super(fromProto);
    }
  }
}
