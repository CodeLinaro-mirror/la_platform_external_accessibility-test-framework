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

import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.Size;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction;
import android.widget.Checkable;
import android.widget.Switch;
import android.widget.TextView;
import androidx.annotation.ChecksSdkIntAtLeast;
import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.ViewAccessibilityUtils;
import com.google.android.apps.common.testing.accessibility.framework.replacements.LayoutParams;
import com.google.android.apps.common.testing.accessibility.framework.replacements.Rect;
import com.google.android.apps.common.testing.accessibility.framework.replacements.SpannableString;
import com.google.android.apps.common.testing.accessibility.framework.replacements.SpannableStringAndroid;
import com.google.android.apps.common.testing.accessibility.framework.replacements.SpannableStringBuilder;
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityNodeInfoExtraDataExtractor.CharacterLocation;
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityNodeInfoExtraDataExtractor.ExtraData;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.checkerframework.dataflow.qual.Pure;

/**
 * Representation of a {@link View} hierarchy for accessibility checking
 *
 * <p>These views hold references to surrounding {@link ViewHierarchyElementAndroid}s in its local
 * view hierarchy and the containing {@link WindowHierarchyElementAndroid}. An individual view may
 * be uniquely identified in the context of its containing {@link WindowHierarchyElementAndroid} by
 * the {@code id} value returned by {@link #getId()}, or it may be uniquely identified in the
 * context of its containing {@link AccessibilityHierarchy} by the {@code long} returned by {@link
 * #getCondensedUniqueId()}.
 */
public class ViewHierarchyElementAndroid extends ViewHierarchyElement {
  @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.R)
  private static final boolean AT_30 = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R);

  @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.Q)
  private static final boolean AT_29 = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q);

  @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.P)
  private static final boolean AT_28 = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P);

  @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.O)
  private static final boolean AT_26 = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O);

  @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.N)
  private static final boolean AT_24 = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N);

  // This field is set to a non-null value after construction.
  private @MonotonicNonNull WindowHierarchyElementAndroid windowElement;

  protected ViewHierarchyElementAndroid(
      int id,
      @Nullable Integer parentId,
      List<Integer> childIds,
      @Nullable CharSequence packageName,
      @Nullable CharSequence className,
      @Nullable CharSequence accessibilityClassName,
      ViewHierarchyElementOrigin origin,
      @Nullable String resourceName,
      @Nullable CharSequence testTag,
      @Nullable SpannableString contentDescription,
      @Nullable SpannableString text,
      @Nullable SpannableString stateDescription,
      boolean isImportantForAccessibility,
      @Nullable Integer importantForAccessibility,
      @Nullable Boolean visibleToUser,
      boolean clickable,
      boolean longClickable,
      boolean contextClickable,
      @Nullable Boolean dismissable,
      boolean focusable,
      @Nullable Boolean editable,
      @Nullable Boolean scrollable,
      @Nullable Boolean canScrollForward,
      @Nullable Boolean canScrollBackward,
      @Nullable Boolean checkable,
      @Nullable Boolean checked,
      @Nullable Boolean hasTouchDelegate,
      boolean isScreenReaderFocusable,
      List<Rect> touchDelegateBounds,
      @Nullable Rect boundsInScreen,
      @Nullable Integer nonclippedHeight,
      @Nullable Integer nonclippedWidth,
      @Nullable Float textSize,
      @Nullable Integer textSizeUnit,
      @Nullable Integer textColor,
      @Nullable Integer backgroundDrawableColor,
      @Nullable Integer typefaceStyle,
      boolean enabled,
      @Nullable Long labeledById,
      @Nullable Long accessibilityTraversalBeforeId,
      @Nullable Long accessibilityTraversalAfterId,
      @Nullable Integer drawingOrder,
      List<Integer> superclassViews,
      List<ViewHierarchyActionAndroid> actionList,
      @Nullable ViewHierarchyCollectionInfoAndroid collectionInfo,
      @Nullable ViewHierarchyRangeInfoAndroid rangeInfo,
      @Nullable LayoutParams layoutParams,
      @Nullable Boolean isShowingHintText,
      @Nullable SpannableString hintText,
      @Nullable Integer hintTextColor,
      @Nullable Integer linkTextColor,
      @Nullable Float alpha,
      List<Rect> textCharacterLocations,
      List<Integer> visibleCharacterLocationIndices,
      @Nullable Boolean isHeading) {
    super(
        id,
        parentId,
        childIds,
        packageName,
        className,
        accessibilityClassName,
        origin,
        resourceName,
        testTag,
        contentDescription,
        text,
        stateDescription,
        isImportantForAccessibility,
        importantForAccessibility,
        visibleToUser,
        clickable,
        longClickable,
        contextClickable,
        dismissable,
        focusable,
        editable,
        scrollable,
        canScrollForward,
        canScrollBackward,
        checkable,
        checked,
        hasTouchDelegate,
        isScreenReaderFocusable,
        touchDelegateBounds,
        boundsInScreen,
        nonclippedHeight,
        nonclippedWidth,
        textSize,
        textSizeUnit,
        textColor,
        backgroundDrawableColor,
        typefaceStyle,
        enabled,
        labeledById,
        accessibilityTraversalBeforeId,
        accessibilityTraversalAfterId,
        drawingOrder,
        superclassViews,
        actionList,
        collectionInfo,
        rangeInfo,
        layoutParams,
        isShowingHintText,
        hintText,
        hintTextColor,
        linkTextColor,
        alpha,
        textCharacterLocations,
        visibleCharacterLocationIndices,
        isHeading);
  }

  /**
   * @return The parent {@link ViewHierarchyElementAndroid} of this view, or {@code null} if this is
   *     a root view.
   * @see AccessibilityNodeInfo#getParent()
   * @see View#getParent()
   */
  @Pure
  @Override
  @Nullable
  public ViewHierarchyElementAndroid getParentView() {
    Integer parentIdTmp = parentId;
    return (parentIdTmp != null) ? getWindow().getViewById(parentIdTmp) : null;
  }

  /**
   * @param atIndex The index of the child {@link ViewHierarchyElementAndroid} to obtain. Must be
   *     &ge 0 and &lt {@link #getChildViewCount()}.
   * @return The requested child, or {@code null} if no such child exists at the given {@code
   *     atIndex}
   * @throws NoSuchElementException if {@code atIndex} is less than 0 or greater than {@code
   *     getChildViewCount() - 1}
   */
  @Override
  public ViewHierarchyElementAndroid getChildView(int atIndex) {
    if ((atIndex < 0) || (childIds == null) || (atIndex >= childIds.size())) {
      throw new NoSuchElementException();
    }
    return getWindow().getViewById(childIds.get(atIndex));
  }

  /**
   * @return an unmodifiable {@link List} containing this {@link ViewHierarchyElementAndroid} and
   *     any descendants, direct or indirect, in depth-first ordering.
   */
  @Override
  public List<ViewHierarchyElementAndroid> getSelfAndAllDescendants() {
    List<ViewHierarchyElementAndroid> listToPopulate = new ArrayList<>();
    listToPopulate.add(this);
    for (int i = 0; i < getChildViewCount(); ++i) {
      listToPopulate.addAll(getChildView(i).getSelfAndAllDescendants());
    }

    return Collections.unmodifiableList(listToPopulate);
  }

  /** Returns the containing {@link WindowHierarchyElementAndroid} of this view. */
  @Override
  public WindowHierarchyElementAndroid getWindow() {

    // The type is explicit because the @MonotonicNonNull field is not read as @Nullable.
    return Preconditions
        .<@org.checkerframework.checker.nullness.qual.Nullable WindowHierarchyElementAndroid>
            checkNotNull(windowElement);
  }

  /**
   * @return the {@link ViewHierarchyElementAndroid} which acts as a label for this element, or
   *     {@code null} if this element is not labeled by another
   * @see AccessibilityNodeInfo#getLabeledBy()
   * @see AccessibilityNodeInfo#getLabelFor()
   * @see View#getLabelFor()
   */
  @Pure
  @Override
  @Nullable
  public ViewHierarchyElementAndroid getLabeledBy() {
    return getViewHierarchyElementById(labeledById);
  }

  /**
   * @return a view before which this one is visited in accessibility traversal
   * @see AccessibilityNodeInfo#getTraversalBefore()
   * @see View#getAccessibilityTraversalBefore()
   */
  @Override
  @Nullable
  public ViewHierarchyElementAndroid getAccessibilityTraversalBefore() {
    return getViewHierarchyElementById(accessibilityTraversalBeforeId);
  }

  /**
   * @return a view after which this one is visited in accessibility traversal
   * @see AccessibilityNodeInfo#getTraversalAfter()
   * @see View#getAccessibilityTraversalAfter()
   */
  @Override
  @Nullable
  public ViewHierarchyElementAndroid getAccessibilityTraversalAfter() {
    return getViewHierarchyElementById(accessibilityTraversalAfterId);
  }

  /**
   * Retrieves the visible bounds of this element in absolute screen coordinates. Suitable for use
   * in Android runtime environments.
   *
   * <p>NOTE: This method provides dimensions that may be reduced in size due to clipping effects
   * from parent elements. To determine nonclipped dimensions, consider using {@link
   * #getNonclippedHeight()} and {@link #getNonclippedWidth}.
   *
   * @param outBounds The destination {@link android.graphics.Rect} into which the view's bounds are
   *     copied, or if this view has no bounds, {@code outBounds}' {@link
   *     android.graphics.Rect#isEmpty()} will return {@code true}.
   * @see android.view.accessibility.AccessibilityNodeInfo#getBoundsInScreen(android.graphics.Rect)
   * @see android.view.View#getGlobalVisibleRect(android.graphics.Rect)
   */
  public void getBoundsInScreen(android.graphics.Rect outBounds) {
    if (boundsInScreen != null) {
      outBounds.set(
          new android.graphics.Rect(
              boundsInScreen.getLeft(),
              boundsInScreen.getTop(),
              boundsInScreen.getRight(),
              boundsInScreen.getBottom()));
    } else {
      outBounds.setEmpty();
    }
  }

  /** Set the containing {@link WindowHierarchyElementAndroid} of this view. */
  void setWindow(WindowHierarchyElementAndroid window) {
    this.windowElement = window;
  }

  /**
   * @param child The child {@link ViewHierarchyElementAndroid} to add as a child of this view
   */
  void addChild(ViewHierarchyElementAndroid child) {
    if (childIds == null) {
      childIds = new ArrayList<>();
    }
    childIds.add(child.id);
  }

  /**
   * Denotes that {@code labelingElement} acts as a label for this element
   *
   * @param labelingElement The element that labels this element, or {@code null} if this element is
   *     not labeled by another
   */
  void setLabeledBy(ViewHierarchyElementAndroid labelingElement) {
    labeledById = (labelingElement != null) ? labelingElement.getCondensedUniqueId() : null;
  }

  /**
   * Sets a view before which this one is visited in accessibility traversal. A screen-reader must
   * visit the content of this view before the content of the one it precedes.
   */
  void setAccessibilityTraversalBefore(ViewHierarchyElementAndroid element) {
    accessibilityTraversalBeforeId = element.getCondensedUniqueId();
  }

  /**
   * Sets a view after which this one is visited in accessibility traversal. A screen-reader must
   * visit the content of the other view before the content of this one.
   */
  void setAccessibilityTraversalAfter(ViewHierarchyElementAndroid element) {
    accessibilityTraversalAfterId = element.getCondensedUniqueId();
  }

  @Nullable
  private ViewHierarchyElementAndroid getViewHierarchyElementById(@Nullable Long id) {
    return (id != null) ? getWindow().getAccessibilityHierarchy().getViewById(id) : null;
  }

  /** Returns a new builder that can build a ViewHierarchyElementAndroid from a View. */
  static Builder newBuilder(
      int id,
      @Nullable ViewHierarchyElementAndroid parent,
      View fromView,
      CustomViewBuilderAndroid customViewBuilder,
      AccessibilityNodeInfoExtraDataExtractor extraDataExtractor) {
    return new Builder(id, parent, fromView, customViewBuilder, extraDataExtractor);
  }

  /**
   * Returns a new builder that can build a ViewHierarchyElementAndroid with extra rendering data
   * from an AccessibilityNodeInfo. If an optional View is provided, it may be used to obtain
   * supplemental information.
   */
  static Builder newBuilder(
      int id,
      @Nullable ViewHierarchyElementAndroid parent,
      AccessibilityNodeInfo fromInfo,
      @Nullable View view,
      @Nullable AccessibilityNodeInfoExtraDataExtractor extraDataExtractor) {
    return new Builder(id, parent, fromInfo, view, extraDataExtractor);
  }

  /**
   * A builder for {@link ViewHierarchyElementAndroid}; obtained using {@link
   * ViewHierarchyElementAndroid#builder}.
   */
  static class Builder {
    private final int id;
    @Nullable private final Integer parentId;
    private final List<Integer> childIds = new ArrayList<>();
    @Nullable private final CharSequence packageName;
    @Nullable private final CharSequence className;
    @Nullable private final CharSequence accessibilityClassName;
    private final ViewHierarchyElementOrigin origin;
    @Nullable private final String resourceName;
    @Nullable private final CharSequence testTag;
    @Nullable private final SpannableString contentDescription;
    @Nullable private final SpannableString text;
    @Nullable private final SpannableString stateDescription;
    private final boolean isImportantForAccessibility;
    @Nullable private final Integer importantForAccessibility;
    @Nullable private final Boolean visibleToUser;
    private final boolean clickable;
    private final boolean longClickable;
    private final boolean contextClickable;
    @Nullable private final Boolean dismissable;
    private final boolean focusable;
    @Nullable private final Boolean editable;
    @Nullable private final Boolean scrollable;
    @Nullable private final Boolean canScrollForward;
    @Nullable private final Boolean canScrollBackward;
    @Nullable private final Boolean checkable;
    @Nullable private final Boolean checked;
    @Nullable private final Boolean hasTouchDelegate;
    private final boolean isScreenReaderFocusable;
    private final List<Rect> touchDelegateBounds;
    @Nullable private final Rect boundsInScreen;
    @Nullable private final Integer nonclippedHeight;
    @Nullable private final Integer nonclippedWidth;
    @Nullable private final Float textSize;
    @Nullable private final Integer textSizeUnit;
    @Nullable private final Integer textColor;
    @Nullable private final Integer backgroundDrawableColor;
    @Nullable private final Integer typefaceStyle;
    private final boolean enabled;
    @Nullable private Long labeledById;
    @Nullable private Long accessibilityTraversalBeforeId;
    @Nullable private Long accessibilityTraversalAfterId;
    private final List<Integer> superclassViews = new ArrayList<>();
    @Nullable private final Integer drawingOrder;
    private ImmutableList<ViewHierarchyActionAndroid> actionList;
    @Nullable private final ViewHierarchyCollectionInfoAndroid collectionInfo;
    @Nullable private final ViewHierarchyRangeInfoAndroid rangeInfo;
    @Nullable private final LayoutParams layoutParams;
    @Nullable private final Boolean isShowingHintText;
    @Nullable private final SpannableString hintText;
    @Nullable private final Integer hintTextColor;
    @Nullable private final Integer linkTextColor;
    @Nullable private final Float alpha;
    private final List<Rect> textCharacterLocations;
    private final List<Integer> visibleCharacterLocationIndices;
    @Nullable private final Boolean isHeading;

    /**
     * Constructs a Builder using information from an AccessibilityNodeInfo. When an optional View
     * is provided, it will be used to obtain additional information.
     */
    Builder(
        int id,
        @Nullable ViewHierarchyElementAndroid parent,
        AccessibilityNodeInfo fromInfo,
        @Nullable View view,
        @Nullable AccessibilityNodeInfoExtraDataExtractor extraDataExtractor) {
      // Bookkeeping
      this.id = id;
      this.parentId = (parent != null) ? parent.getId() : null;

      ExtraData extraData =
          (extraDataExtractor != null) ? extraDataExtractor.getExtraData(fromInfo) : null;

      this.resourceName = fromInfo.getViewIdResourceName();
      this.testTag = (extraData == null) ? null : extraData.getTestTag();
      this.editable = fromInfo.isEditable();
      this.accessibilityClassName = fromInfo.getClassName();
      this.visibleToUser = fromInfo.isVisibleToUser();

      ImmutableList.Builder<ViewHierarchyActionAndroid> actionBuilder =
          new ImmutableList.Builder<>();
      this.actionList =
          actionBuilder
              .addAll(
                  Lists.transform(
                      fromInfo.getActionList(),
                      action -> ViewHierarchyActionAndroid.newBuilder(action).build()))
              .build();

      // API 23+ properties
      this.contextClickable = fromInfo.isContextClickable();

      // API 24+ properties
      this.drawingOrder = AT_24 ? fromInfo.getDrawingOrder() : null;
      this.isImportantForAccessibility = AT_24 ? fromInfo.isImportantForAccessibility() : true;

      // API 28+ properties
      this.isScreenReaderFocusable = AT_28 && fromInfo.isScreenReaderFocusable();

      // API 30+ properties
      this.stateDescription =
          AT_30 ? SpannableStringAndroid.valueOf(fromInfo.getStateDescription()) : null;

      // Base properties
      this.packageName = fromInfo.getPackageName();
      this.contentDescription = SpannableStringAndroid.valueOf(fromInfo.getContentDescription());
      this.clickable = fromInfo.isClickable();
      this.longClickable = fromInfo.isLongClickable();
      this.dismissable = fromInfo.isDismissable();
      this.focusable = fromInfo.isFocusable();
      this.scrollable = fromInfo.isScrollable();
      this.canScrollForward =
          fromInfo.getActionList().contains(AccessibilityAction.ACTION_SCROLL_FORWARD);
      this.canScrollBackward =
          fromInfo.getActionList().contains(AccessibilityAction.ACTION_SCROLL_BACKWARD);
      this.checkable = fromInfo.isCheckable();
      this.checked = fromInfo.isChecked();
      this.hasTouchDelegate = getHasTouchDelegate(fromInfo, view);
      this.touchDelegateBounds = new ArrayList<>(); // Populated after construction
      android.graphics.Rect tempRect = new android.graphics.Rect();
      fromInfo.getBoundsInScreen(tempRect);
      this.boundsInScreen =
          (view == null)
              ? new Rect(tempRect.left, tempRect.top, tempRect.right, tempRect.bottom)

              : getBoundsInScreen(view);
      this.enabled = fromInfo.isEnabled();
      this.collectionInfo =
          fromInfo.getCollectionInfo() == null
              ? null
              : new ViewHierarchyCollectionInfoAndroid(fromInfo.getCollectionInfo());
      this.rangeInfo =
          fromInfo.getRangeInfo() == null
              ? null
              : new ViewHierarchyRangeInfoAndroid(fromInfo.getRangeInfo());

      this.isShowingHintText = AT_26 ? fromInfo.isShowingHintText() : null;
      this.text = SpannableStringAndroid.valueOf(fromInfo.getText());
      this.hintText = AT_26 ? SpannableStringAndroid.valueOf(fromInfo.getHintText()) : null;
      ImmutableList<CharacterLocation> characterLocations =
          (extraData != null) ? extraData.getTextCharacterLocations() : null;
      this.visibleCharacterLocationIndices =
          (characterLocations == null)
              ? ImmutableList.of()
              : characterLocations.stream()
                  .map(CharacterLocation::getIndex)
                  .collect(ImmutableList.toImmutableList());

      this.textCharacterLocations =
          (characterLocations == null)
              ? ImmutableList.of()
              : characterLocations.stream()
                  .map(CharacterLocation::getRect)
                  .collect(ImmutableList.toImmutableList());

      this.textSize = (extraData != null) ? extraData.getTextSize() : null;
      this.textSizeUnit = (extraData != null) ? extraData.getTextSizeUnit() : null;
      Size layoutSize = (extraData != null) ? extraData.getLayoutSize() : null;
      this.layoutParams =
          (layoutSize == null)
              ? null
              : new LayoutParams(layoutSize.getWidth(), layoutSize.getHeight());

      // Use colors and alpha from the ExtraData if available, otherwise fall back to the View if
      // available.
      Integer backgroundDrawableColor = (extraData == null) ? null : extraData.getBackgroundColor();
      this.backgroundDrawableColor =
          (backgroundDrawableColor != null)
              ? backgroundDrawableColor
              : (view == null ? null : getBackgroundDrawableColor(view));
      Integer textColor = (extraData != null) ? extraData.getTextColor() : null;
      this.textColor =
          (textColor != null)
              ? textColor
              : (view instanceof TextView textView ? textView.getCurrentTextColor() : null);
      Integer hintTextColor = (extraData != null) ? extraData.getHintTextColor() : null;
      this.hintTextColor =
          (hintTextColor != null)
              ? hintTextColor
              : (view instanceof TextView textView ? textView.getCurrentHintTextColor() : null);
      Integer linkTextColor = (extraData != null) ? extraData.getLinkTextColor() : null;
      this.linkTextColor =
          (linkTextColor != null)
              ? linkTextColor
              : (view instanceof TextView textView ? getCurrentLinkTextColor(textView) : null);
      Float alpha = (extraData != null) ? extraData.getAlpha() : null;
      this.alpha = (alpha != null) ? alpha : (view == null ? null : view.getAlpha());

      this.typefaceStyle =
          (view instanceof TextView textView)
              ? ((textView.getTypeface() != null) ? textView.getTypeface().getStyle() : null)
              : null;

      if (view == null) {
        this.className = fromInfo.getClassName();
        this.nonclippedHeight = null;
        this.nonclippedWidth = null;
        this.importantForAccessibility = null;
      } else {
        this.className = view.getClass().getName();
        this.nonclippedHeight = view.getHeight();
        this.nonclippedWidth = view.getWidth();
        this.importantForAccessibility = view.getImportantForAccessibility();
      }

      this.isHeading = AT_28 ? fromInfo.isHeading() : null;
      origin = computeOrigin(className, parent);
    }

    /** Constructs a Builder using information from a View. */
    private Builder(
        int id,
        @Nullable ViewHierarchyElementAndroid parent,
        View fromView,
        CustomViewBuilderAndroid customViewBuilder,
        AccessibilityNodeInfoExtraDataExtractor extraDataExtractor) {
      // Bookkeeping
      this.id = id;
      this.parentId = (parent != null) ? parent.getId() : null;

      this.drawingOrder = null;

      this.scrollable = fromView.isScrollContainer();

      // Base properties
      this.visibleToUser = ViewAccessibilityUtils.isVisibleToUser(fromView);
      this.className = fromView.getClass().getName();
      this.accessibilityClassName = fromView.getAccessibilityClassName();
      this.packageName = fromView.getContext().getPackageName();
      this.resourceName = ViewAccessibilityUtils.getResourceNameForView(fromView);
      this.testTag = null;
      this.contentDescription = SpannableStringAndroid.valueOf(fromView.getContentDescription());
      this.stateDescription =
          AT_30 ? SpannableStringAndroid.valueOf(fromView.getStateDescription()) : null;
      this.enabled = fromView.isEnabled();
      if (fromView instanceof TextView textView) {
        CharSequence text = textView.getText();
        // Mimic the way Switch and SwitchCompat initialize AccessibilityNodeInfo.
        if ((fromView instanceof Switch swtch) && !AT_30) {
          CharSequence switchText = swtch.isChecked() ? swtch.getTextOn() : swtch.getTextOff();
          this.text =
              new SpannableStringBuilder()
                  .append(SpannableStringAndroid.valueOf(text))
                  .appendWithSeparator(SpannableStringAndroid.valueOf(switchText))
                  .build();
        } else {
          this.text = SpannableStringAndroid.valueOf(text);
        }
        this.textSize = textView.getTextSize();
        this.textSizeUnit = AT_30 ? textView.getTextSizeUnit() : null;
        this.textColor = textView.getCurrentTextColor();
        this.typefaceStyle =
            (textView.getTypeface() != null) ? textView.getTypeface().getStyle() : null;
        this.hintText = SpannableStringAndroid.valueOf(textView.getHint());
        this.hintTextColor = textView.getCurrentHintTextColor();
        this.linkTextColor = getCurrentLinkTextColor(textView);

        ImmutableList<CharacterLocation> characterLocations =
            extraDataExtractor.getTextCharacterLocations(textView);
        this.visibleCharacterLocationIndices =
            characterLocations.stream()
                .map(CharacterLocation::getIndex)
                .collect(ImmutableList.toImmutableList());

        this.textCharacterLocations =
            characterLocations.stream()
                .map(CharacterLocation::getRect)
                .collect(ImmutableList.toImmutableList());

      } else {
        this.text = null;
        this.textSize = null;
        this.textSizeUnit = null;
        this.textColor = null;
        this.typefaceStyle = null;
        this.hintText = null;
        this.hintTextColor = null;
        this.linkTextColor = null;
        this.textCharacterLocations = ImmutableList.of();
        this.visibleCharacterLocationIndices = ImmutableList.of();
      }

      this.isImportantForAccessibility = fromView.isImportantForAccessibility();
      this.importantForAccessibility = fromView.getImportantForAccessibility();
      this.backgroundDrawableColor = getBackgroundDrawableColor(fromView);
      this.clickable = fromView.isClickable();
      this.longClickable = fromView.isLongClickable();
      this.contextClickable = fromView.isContextClickable();
      this.dismissable = false; // Unavailable from View API
      this.focusable = fromView.isFocusable();
      this.editable = ViewAccessibilityUtils.isViewEditable(fromView);
      this.canScrollForward =
          (fromView.canScrollVertically(1) || fromView.canScrollHorizontally(1));
      this.canScrollBackward =
          (fromView.canScrollVertically(-1) || fromView.canScrollHorizontally(-1));
      this.checkable = customViewBuilder.isCheckable(fromView);
      this.checked = (fromView instanceof Checkable checkable) ? checkable.isChecked() : null;
      this.hasTouchDelegate = (fromView.getTouchDelegate() != null);
      this.isScreenReaderFocusable = AT_28 && fromView.isScreenReaderFocusable();
      this.touchDelegateBounds = ImmutableList.of(); // Unavailable from the View API
      this.boundsInScreen = getBoundsInScreen(fromView);
      this.nonclippedHeight = fromView.getHeight();
      this.nonclippedWidth = fromView.getWidth();
      this.alpha = fromView.getAlpha();
      this.actionList = ImmutableList.of(); // Unavailable from the View API
      this.collectionInfo = null; // Unavailable from View API
      this.rangeInfo = null; // Unavailable from View API, but not needed for current checks
      this.isShowingHintText = null; // Not available from View API

      ViewGroup.LayoutParams layoutParams = fromView.getLayoutParams();
      this.layoutParams =
          (layoutParams == null) ? null : new LayoutParams(layoutParams.width, layoutParams.height);

      this.isHeading = AT_28 ? fromView.isAccessibilityHeading() : null;
      origin = computeOrigin(className, parent);
    }

    public ViewHierarchyElementAndroid build() {
      return new ViewHierarchyElementAndroid(
          id,
          parentId,
          childIds,
          packageName,
          className,
          accessibilityClassName,
          origin,
          resourceName,
          testTag,
          contentDescription,
          text,
          stateDescription,
          isImportantForAccessibility,
          importantForAccessibility,
          visibleToUser,
          clickable,
          longClickable,
          contextClickable,
          dismissable,
          focusable,
          editable,
          scrollable,
          canScrollForward,
          canScrollBackward,
          checkable,
          checked,
          hasTouchDelegate,
          isScreenReaderFocusable,
          touchDelegateBounds,
          boundsInScreen,
          nonclippedHeight,
          nonclippedWidth,
          textSize,
          textSizeUnit,
          textColor,
          backgroundDrawableColor,
          typefaceStyle,
          enabled,
          labeledById,
          accessibilityTraversalBeforeId,
          accessibilityTraversalAfterId,
          drawingOrder,
          superclassViews,
          actionList,
          collectionInfo,
          rangeInfo,
          layoutParams,
          isShowingHintText,
          hintText,
          hintTextColor,
          linkTextColor,
          alpha,
          textCharacterLocations,
          visibleCharacterLocationIndices,
          isHeading);
    }

    /** Try to get whether the View has a touch delegate. */
    @Nullable
    private static Boolean getHasTouchDelegate(
        AccessibilityNodeInfo fromInfo, @Nullable View view) {
      if (AT_29) {
        return fromInfo.getTouchDelegateInfo() != null;
      }
      return (view != null) ? view.getTouchDelegate() != null : null;
    }

    /** Try to get the background color of the View. */
    @Nullable
    private static Integer getBackgroundDrawableColor(View fromView) {
      Drawable background = fromView.getBackground();
      return (background instanceof ColorDrawable colorDrawable) ? colorDrawable.getColor() : null;
    }

    /** Try to get the link text color of the TextView. */
    @Nullable
    private static Integer getCurrentLinkTextColor(TextView fromView) {
      ColorStateList colorStateList = fromView.getLinkTextColors();
      if (colorStateList == null) {
        return null;
      }
      return colorStateList.getColorForState(
          fromView.getDrawableState(), colorStateList.getDefaultColor());
    }

    /**
     * Try to match the result from {@link View#getBoundsOnScreen}, which is not part of the public
     * SDK.
     *
     * <p>There may be subtle differences between the bounds from a View instance compared to that
     * of its AccessibilityNodeInfo. The latter uses View#getBoundsOnScreen method.
     */
    @Nullable
    private static Rect getBoundsInScreen(View fromView) {
      android.graphics.Rect tempRect = new android.graphics.Rect();
      if (!fromView.getGlobalVisibleRect(tempRect)) {
        return null;
      }

      int[] locationOnScreen = new int[2];
      int[] locationInWindow = new int[2];
      fromView.getLocationOnScreen(locationOnScreen);
      fromView.getLocationInWindow(locationInWindow);

      // Usually these offsets will be zero, except when the view is in a dialog window.
      int xOffset = locationOnScreen[0] - locationInWindow[0];
      int yOffset = locationOnScreen[1] - locationInWindow[1];
      tempRect.offset(xOffset, yOffset);
      return new Rect(tempRect.left, tempRect.top, tempRect.right, tempRect.bottom);
    }
  }
}
