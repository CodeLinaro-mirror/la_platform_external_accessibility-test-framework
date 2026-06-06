package com.google.android.apps.common.testing.accessibility.framework.uielement;

import static android.view.accessibility.AccessibilityNodeInfo.EXTRA_DATA_RENDERING_INFO_KEY;
import static android.view.accessibility.AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_LENGTH;
import static android.view.accessibility.AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_START_INDEX;
import static android.view.accessibility.AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_KEY;
import static java.lang.Math.ceil;
import static java.lang.Math.floor;
import static java.lang.Math.min;

import android.graphics.RectF;
import android.os.Build;
import android.os.Build.VERSION;
import android.os.Build.VERSION_CODES;
import android.os.Bundle;
import android.os.Parcelable;
import android.util.Size;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.annotation.VisibleForTesting;
import com.google.android.apps.common.testing.accessibility.framework.replacements.Rect;
import com.google.android.apps.common.testing.accessibility.framework.replacements.TextUtils;
import com.google.common.collect.ImmutableList;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import java.util.Objects;

/** Extracts extra data from the View associated with an {@link AccessibilityNodeInfo}. */
public class AccessibilityNodeInfoExtraDataExtractor {
  /** The value of color properties when they are not set. */
  private static final int UNDEFINED_COLOR = 0;

  /** The value of some properties (ex. text size or alphawhen they are not set. */
  private static final float UNDEFINED_VALUE = -1;

  /**
   * See
   * https://developer.android.com/reference/kotlin/androidx/compose/ui/semantics/package-summary#(androidx.compose.ui.semantics.SemanticsPropertyReceiver).testTag()
   */
  static final String EXTRA_DATA_TEST_TAG = "androidx.compose.ui.semantics.testTag";

  private final boolean obtainCharacterLocations;
  @VisibleForTesting final boolean obtainRenderingInfo;

  /** The maximum allowed length of the requested text location data. */
  @Nullable private final Integer characterLocationArgMaxLength;

  /**
   * @param obtainCharacterLocations whether character locations are desired
   * @param obtainRenderingInfo whether rendering info is desired
   * @param characterLocationArgMaxLength The maximum allowed length of the requested text location
   *     data
   */
  public AccessibilityNodeInfoExtraDataExtractor(
      boolean obtainCharacterLocations,
      boolean obtainRenderingInfo,
      @Nullable Integer characterLocationArgMaxLength) {
    this.obtainCharacterLocations = obtainCharacterLocations;
    this.obtainRenderingInfo = obtainRenderingInfo;
    this.characterLocationArgMaxLength = characterLocationArgMaxLength;
  }

  public ExtraData getExtraData(AccessibilityNodeInfo fromInfo) {
    ExtraData extraData = new ExtraData();

    if (obtainCharacterLocations && (VERSION.SDK_INT >= VERSION_CODES.O)) {
      fetchTextCharacterLocations(fromInfo, extraData, characterLocationArgMaxLength);
    }

    if (obtainRenderingInfo && (VERSION.SDK_INT >= VERSION_CODES.R)) {
      fetchRenderingInfo(fromInfo, extraData);
    }

    if (VERSION.SDK_INT >= VERSION_CODES.O) {
      fetchTestTag(fromInfo, extraData);
    }
    return extraData;
  }

  /**
   * Gets the locations of each visible text character for the {@code TextView}'s text.
   *
   * @param textView The {@link TextView} which may have a text
   * @return An immutable list of {@link CharacterLocation}s, or an empty list if the text is empty
   *     or the character locations are not available.
   */
  ImmutableList<CharacterLocation> getTextCharacterLocations(TextView textView) {
    return getTextCharacterLocations(textView, characterLocationArgMaxLength);
  }

  @VisibleForTesting
  ImmutableList<CharacterLocation> getTextCharacterLocations(
      TextView textView, @Nullable Integer characterLocationArgMaxLength) {
    return (obtainCharacterLocations && (VERSION.SDK_INT >= VERSION_CODES.O))
        ? getTextCharacterLocationsAux(textView, characterLocationArgMaxLength)
        : ImmutableList.of();
  }

  @RequiresApi(VERSION_CODES.O)
  private static ImmutableList<CharacterLocation> getTextCharacterLocationsAux(
      TextView textView, @Nullable Integer maxCharacterLocationLength) {
    CharSequence text = textView.getText();
    if (TextUtils.isEmpty(text) || (textView.getLayout() == null)) {
      return ImmutableList.of();
    }

    AccessibilityNodeInfo nodeInfo = AccessibilityNodeInfo.obtain();
    Bundle args = createTextCharacterLocationsRequestBundle(text, maxCharacterLocationLength);
    try {
      textView.addExtraDataToAccessibilityNodeInfo(
          nodeInfo, EXTRA_DATA_TEXT_CHARACTER_LOCATION_KEY, args);
    } catch (NullPointerException ex) {
      // TextView.addExtraDataToAccessibilityNodeInfo throws NPE when shadows are used.
      return ImmutableList.of();
    }

    ImmutableList<CharacterLocation> locations =
        parseCharacterLocationsFromExtras(nodeInfo.getExtras());
    return (locations == null) ? ImmutableList.of() : locations;
  }

  /**
   * Retrieves the rendering info (text size, text size unit and layout size) and stores it in
   * {@code extraData}.
   *
   * <p>The results will be {@code null} if the info is not available.
   *
   * @param fromInfo The node of interest
   * @param extraData destination for rendering info
   */
  @RequiresApi(VERSION_CODES.R)
  private static void fetchRenderingInfo(AccessibilityNodeInfo fromInfo, ExtraData extraData) {
    if (safeRefreshWithExtraData(fromInfo, EXTRA_DATA_RENDERING_INFO_KEY, new Bundle())) {
      AccessibilityNodeInfo.ExtraRenderingInfo extraRenderingInfo =
          fromInfo.getExtraRenderingInfo();
      if (extraRenderingInfo == null) {
        return;
      }
      float size = extraRenderingInfo.getTextSizeInPx();
      if (size >= 0) {
        extraData.setTextSize(size);
      }
      int textSizeUnit = extraRenderingInfo.getTextSizeUnit();
      if (textSizeUnit != UNDEFINED_VALUE) {
        extraData.setTextSizeUnit(textSizeUnit);
      }
      Size layoutSize = extraRenderingInfo.getLayoutSize();
      if (layoutSize != null) {
        extraData.setLayoutSize(layoutSize);
      }

      if (VERSION.SDK_INT >= VERSION_CODES.CINNAMON_BUN) {
        recordColors(extraRenderingInfo, extraData);
      }
    }
  }

  @RequiresApi(VERSION_CODES.CINNAMON_BUN)
  private static void recordColors(
      AccessibilityNodeInfo.ExtraRenderingInfo extraRenderingInfo, ExtraData extraData) {
    int textColor = extraRenderingInfo.getTextColor();
    if (textColor != UNDEFINED_COLOR) {
      extraData.setTextColor(textColor);
    }
    int hintTextColor = extraRenderingInfo.getHintTextColor();
    if (hintTextColor != UNDEFINED_COLOR) {
      extraData.setHintTextColor(hintTextColor);
    }
    int linkTextColor = extraRenderingInfo.getLinkTextColor();
    if (linkTextColor != UNDEFINED_COLOR) {
      extraData.setLinkTextColor(linkTextColor);
    }
    int backgroundColor = extraRenderingInfo.getBackgroundColor();
    if (backgroundColor != UNDEFINED_COLOR) {
      extraData.setBackgroundColor(backgroundColor);
    }
    float alpha = extraRenderingInfo.getAlpha();
    if (alpha != UNDEFINED_VALUE) {
      extraData.setAlpha(alpha);
    }
  }

  /**
   * Retrieves the locations of each visible text character in screen coordinates and stores them in
   * {@code extraData}.
   *
   * <p>The result will be an empty list if the text is {@code null} or an empty string, and will be
   * {@code null} if the character locations are not available.
   *
   * @param fromInfo The {@link AccessibilityNodeInfo} which may have a text
   * @param extraData destination for locations
   */
  @RequiresApi(VERSION_CODES.O)
  private static void fetchTextCharacterLocations(
      AccessibilityNodeInfo fromInfo,
      ExtraData extraData,
      @Nullable Integer maxCharacterLocationLength) {
    CharSequence text = fromInfo.getText();
    if (TextUtils.isEmpty(text)) {
      extraData.setTextCharacterLocations(ImmutableList.of());
    } else {
      Bundle args = createTextCharacterLocationsRequestBundle(text, maxCharacterLocationLength);
      if (safeRefreshWithExtraData(fromInfo, EXTRA_DATA_TEXT_CHARACTER_LOCATION_KEY, args)) {
        ImmutableList<CharacterLocation> locations =
            parseCharacterLocationsFromExtras(fromInfo.getExtras());
        if (locations != null) {
          extraData.setTextCharacterLocations(locations);
        }
      }
    }
  }

  @RequiresApi(VERSION_CODES.O)
  @Nullable
  private static ImmutableList<CharacterLocation> parseCharacterLocationsFromExtras(Bundle extras) {
    Parcelable[] data = extras.getParcelableArray(EXTRA_DATA_TEXT_CHARACTER_LOCATION_KEY);
    if (data == null) {
      return null;
    }

    ImmutableList.Builder<CharacterLocation> charLocations = ImmutableList.builder();
    for (int i = 0; i < data.length; i++) {
      Parcelable item = data[i];
      if (item instanceof RectF rectF) {
        // Rounds "out" the rectangle by choosing the floor of top and left, and the ceiling of
        // right and bottom.
        charLocations.add(
            new CharacterLocation(
                i,
                new Rect(
                    (int) floor(rectF.left),
                    (int) floor(rectF.top),
                    (int) ceil(rectF.right),
                    (int) ceil(rectF.bottom))));
      }
    }

    return charLocations.build();
  }

  @RequiresApi(VERSION_CODES.O)
  private static Bundle createTextCharacterLocationsRequestBundle(
      CharSequence text, @Nullable Integer maxCharacterLocationLength) {
    Bundle args = new Bundle();
    args.putInt(EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_START_INDEX, 0);
    args.putInt(
        EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_LENGTH,
        (maxCharacterLocationLength == null)
            ? text.length()
            : min(maxCharacterLocationLength, text.length()));
    return args;
  }

  /**
   * Retrieves the Compose testTag and stores it in {@code extraData}.
   *
   * <p>The result will be {@code null} if a testTag has not been set.
   *
   * @param fromInfo The {@link AccessibilityNodeInfo} which may have a test tag
   * @param extraData destination for the testTag
   */
  @RequiresApi(VERSION_CODES.O)
  private static void fetchTestTag(AccessibilityNodeInfo fromInfo, ExtraData extraData) {
    if (safeRefreshWithExtraData(fromInfo, EXTRA_DATA_TEST_TAG, new Bundle())) {
      CharSequence testTag = fromInfo.getExtras().getCharSequence(EXTRA_DATA_TEST_TAG);
      if (testTag != null) {
        extraData.setTestTag(testTag);
      }
    }
  }

  /**
   * Calls AccessibilityNodeInfo#refreshWithExtraData(String, Bundle) if {@code fromInfo} supports
   * {@code extraDataKey}, and handles any thrown IllegalStateException if this code is being run in
   * a Robolectric test. refreshWithExtraData throws an IllegalStateException when it is called on a
   * sealed instance.
   *
   * @return {@code true} iff the refresh succeeded.
   */
  private static boolean safeRefreshWithExtraData(
      AccessibilityNodeInfo fromInfo, String extraDataKey, Bundle args) {
    if ((VERSION.SDK_INT >= VERSION_CODES.O)
        && !fromInfo.getAvailableExtraData().contains(extraDataKey)) {
      return false;
    }
    try {
      return fromInfo.refreshWithExtraData(extraDataKey, args);
    } catch (IllegalStateException e) {
      if (isRobolectric()) {
        return false;
      }
      throw e;
    }
  }

  private static boolean isRobolectric() {
    return Objects.equals(Build.FINGERPRINT, "robolectric");
  }

  /** Holds a character's location in screen coordinates and its index in the text. */
  static class CharacterLocation {
    private final int index; // Index of the character in the text.
    private final Rect rect; // Location of the character in screen coordinates.

    public CharacterLocation(int index, Rect rect) {
      this.index = index;
      this.rect = rect;
    }

    /** Returns the index of the character in the text. */
    public int getIndex() {
      return index;
    }

    /** Returns the location of the character in screen coordinates. */
    public Rect getRect() {
      return rect;
    }
  }

  /**
   * Holder for information about an {@link AccessibilityNodeInfo} that is obtained through calls to
   * {@link View#addExtraDataToAccessibilityNodeInfo(AccessibilityNodeInfo, String, Bundle)} and
   * {@link AccessibilityNodeInfo#refreshWithExtraData(String, Bundle)}. The availability of each
   * field depends on the API level of the device and whether the corresponding data is available
   * for the node.
   */
  public static class ExtraData {
    @Nullable private Float textSize = null;
    @Nullable private Integer textSizeUnit = null;
    @Nullable private Size layoutSize = null;
    @Nullable private ImmutableList<CharacterLocation> textCharacterLocations = null;
    @Nullable private CharSequence testTag = null;
    @Nullable private Integer textColor = null;
    @Nullable private Integer hintTextColor = null;
    @Nullable private Integer linkTextColor = null;
    @Nullable private Integer backgroundColor = null;
    @Nullable private Float alpha = null;

    ExtraData() {}

    /**
     * Gets the text size if the node is a {@code TextView}.
     *
     * <p>Returns {@code null} if {@code obtainRenderingInfo} was {@code false}, or if the text size
     * is not available.
     *
     * @return the text size in px
     */
    @Nullable
    public Float getTextSize() {
      return textSize;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    public ExtraData setTextSize(Float textSize) {
      this.textSize = textSize;
      return this;
    }

    /**
     * Gets the text size unit defined by the developer if {@code obtainRenderingInfo} is {@code
     * true}.
     *
     * <p>Returns {@code null} if {@code obtainRenderingInfo} was {@code false}, or if the text size
     * unit is not available.
     *
     * @return the dimension type of the text size unit originally defined.
     * @see android.util.TypedValue#TYPE_DIMENSION
     */
    @Nullable
    public Integer getTextSizeUnit() {
      return textSizeUnit;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    ExtraData setTextSizeUnit(Integer textSizeUnit) {
      this.textSizeUnit = textSizeUnit;
      return this;
    }

    /**
     * Gets the size object containing the height and the width of {@link
     * android.view.ViewGroup.LayoutParams} if the node is a {@link ViewGroup} or a {@link
     * TextView}, or null otherwise.
     *
     * <p>Returns {@code null} if {@code obtainRenderingInfo} was {@code false}, or if the text size
     * unit is not available.
     *
     * @see android.view.accessibility.AccessibilityNodeInfo.ExtraRenderingInfo#getLayoutSize
     */
    @Nullable
    public Size getLayoutSize() {
      return layoutSize;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    ExtraData setLayoutSize(Size layoutSize) {
      this.layoutSize = layoutSize;
      return this;
    }

    /**
     * Returns the current color selected for primary text if the node has visible text. If the
     * color has not been set or is unavailable, returns {@code null}.
     *
     * @see android.view.accessibility.AccessibilityNodeInfo.ExtraRenderingInfo#getTextColor
     */
    @Nullable
    public Integer getTextColor() {
      return textColor;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    ExtraData setTextColor(int color) {
      this.textColor = color;
      return this;
    }

    /**
     * Returns the current color selected to paint the hint text if the node has hint text. If the
     * color has not been set or is unavailable, returns {@code null}.
     *
     * @see android.view.accessibility.AccessibilityNodeInfo.ExtraRenderingInfo#getHintTextColor
     */
    @Nullable
    public Integer getHintTextColor() {
      return hintTextColor;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    ExtraData setHintTextColor(int color) {
      this.hintTextColor = color;
      return this;
    }

    /**
     * Returns the current color selected to paint the link text if the node has link text. If the
     * color has not been set or is unavailable, returns {@code null}.
     *
     * @see android.view.accessibility.AccessibilityNodeInfo.ExtraRenderingInfo#getLinkTextColor
     */
    @Nullable
    public Integer getLinkTextColor() {
      return linkTextColor;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    ExtraData setLinkTextColor(int color) {
      this.linkTextColor = color;
      return this;
    }

    /**
     * Returns the background color of the node if it is a {@link
     * android.graphics.drawable.ColorDrawable}. If the color has not been set or is unavailable,
     * returns {@code null}.
     *
     * @see android.view.accessibility.AccessibilityNodeInfo.ExtraRenderingInfo#getBackgroundColor
     */
    @Nullable
    public Integer getBackgroundColor() {
      return backgroundColor;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    ExtraData setBackgroundColor(int color) {
      this.backgroundColor = color;
      return this;
    }

    /**
     * Returns the opacity of the node if it is available, otherwise {@code null}.
     *
     * @see android.view.accessibility.AccessibilityNodeInfo.ExtraRenderingInfo#getAlpha
     */
    @Nullable
    public Float getAlpha() {
      return alpha;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    ExtraData setAlpha(float alpha) {
      this.alpha = alpha;
      return this;
    }

    /**
     * Gets the screen coordinates and text index of each visible character.
     *
     * <p>Character locations are only computed if {@code obtainCharacterLocations} was set to
     * {@code true}
     *
     * @return An immutable list of {@link CharacterLocation}s, or {@code null} if the data is
     *     unavailable.
     */
    @Nullable
    public ImmutableList<CharacterLocation> getTextCharacterLocations() {
      return textCharacterLocations;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    ExtraData setTextCharacterLocations(ImmutableList<CharacterLocation> textCharacterLocations) {
      this.textCharacterLocations = textCharacterLocations;
      return this;
    }

    /**
     * Gets the Compose testTag if one has been set.
     *
     * @return The Compose testTag or {@code null} if one has not been set
     */
    @Nullable
    public CharSequence getTestTag() {
      return testTag;
    }

    @CanIgnoreReturnValue
    @VisibleForTesting
    ExtraData setTestTag(CharSequence testTag) {
      this.testTag = testTag;
      return this;
    }
  }
}
