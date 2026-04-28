/*
 * Copyright (C) 2015 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy of
 * the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package com.google.android.apps.common.testing.accessibility.framework.uielement;

import static com.google.common.base.Preconditions.checkNotNull;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.WindowManager;
import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.uielement.proto.AccessibilityHierarchyProtos.DeviceStateProto;
import com.google.errorprone.annotations.Immutable;
import java.util.Locale;

/**
 * Representation of the state of a device at the time an {@link AccessibilityHierarchy} is
 * captured.
 *
 * <p>Display properties, such as screen resolution and pixel density, are stored within {@link
 * DisplayInfoAndroid} and as fields in the associated {@link DeviceStateProto}.
 */
@Immutable
public class DeviceStateAndroid extends DeviceState {

  private DeviceStateAndroid(
      int sdkVersion,
      Locale locale,
      DisplayInfoAndroid defaultDisplayInfo,
      @Nullable Float fontScale,
      boolean hasFeatureWatch) {
    super(sdkVersion, locale, defaultDisplayInfo, fontScale, hasFeatureWatch);
  }

  @Override
  protected String getLanguageTag() {
    return locale.toLanguageTag();
  }

  private static Locale getLocaleFromLanguageTag(String languageTag) {
    return Locale.forLanguageTag(languageTag);
  }

  /** Returns a new builder that can build a DeviceStateAndroid from a context. */
  static Builder newBuilder(Context context) {
    return new Builder(context);
  }

  /** Returns a new builder that can build a DeviceStateAndroid from a proto. */
  static Builder newBuilder(DeviceStateProto fromProto) {
    return new Builder(checkNotNull(fromProto));
  }

  /**
   * A builder for {@link DeviceStateAndroid}; obtained using {@link DeviceStateAndroid#builder}.
   */
  public static class Builder {
    private final int sdkVersion;
    private final Locale locale;
    private final DisplayInfoAndroid defaultDisplayInfo;
    @Nullable private final Float fontScale;
    private final boolean hasFeatureWatch;

    // dereference of possibly-null reference wm
    @SuppressWarnings("nullness:dereference.of.nullable")
    Builder(Context context) {
      WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
      defaultDisplayInfo = DisplayInfoAndroid.newBuilder(wm.getDefaultDisplay()).build();
      sdkVersion = Build.VERSION.SDK_INT;
      locale = Locale.getDefault();
      fontScale = context.getResources().getConfiguration().fontScale;
      hasFeatureWatch = hasFeatureWatch(context);
    }

    Builder(DeviceStateProto fromProto) {
      sdkVersion = fromProto.getSdkVersion();
      defaultDisplayInfo = DisplayInfoAndroid.newBuilder(fromProto.getDefaultDisplayInfo()).build();
      String languageTag = fromProto.getLocale();
      // Use the default Locale if no locale was recorded in the proto.
      // This is for backward compatibility.
      locale = languageTag.isEmpty() ? Locale.getDefault() : getLocaleFromLanguageTag(languageTag);
      fontScale = fromProto.hasFontScale() ? fromProto.getFontScale() : null;
      hasFeatureWatch = fromProto.getFeatureWatch();
    }

    private static boolean hasFeatureWatch(Context context) {
      return context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_WATCH);
    }

    public DeviceStateAndroid build() {
      return new DeviceStateAndroid(
          sdkVersion, locale, defaultDisplayInfo, fontScale, hasFeatureWatch);
    }
  }
}
