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
import static com.google.common.collect.ImmutableList.toImmutableList;

import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.ViewHierarchyElementUtils;
import com.google.android.apps.common.testing.accessibility.framework.replacements.LayoutParams;
import com.google.android.apps.common.testing.accessibility.framework.replacements.Rect;
import com.google.android.apps.common.testing.accessibility.framework.replacements.SpannableString;
import com.google.android.apps.common.testing.accessibility.framework.replacements.TextUtils;
import com.google.android.apps.common.testing.accessibility.framework.uielement.proto.AccessibilityHierarchyProtos.ViewHierarchyActionProto;
import com.google.android.apps.common.testing.accessibility.framework.uielement.proto.AccessibilityHierarchyProtos.ViewHierarchyElementProto;
import com.google.android.apps.common.testing.accessibility.framework.uielement.proto.AndroidFrameworkProtos.RectProto;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.checkerframework.dataflow.qual.Pure;

/**
 * Representation of a {@link android.view.View} hierarchy for accessibility checking
 *
 * <p>These views hold references to surrounding {@link ViewHierarchyElement}s in its local view
 * hierarchy and the containing {@link WindowHierarchyElement}. An individual view may be uniquely
 * identified in the context of its containing {@link WindowHierarchyElement} by the {@code id}
 * value returned by {@link #getId()}, or it may be uniquely identified in the context of its
 * containing {@link AccessibilityHierarchy} by the {@code long} returned by {@link
 * #getCondensedUniqueId()}.
 */
public class ViewHierarchyElement {
  /** className on an element that holds View content from a Compose AndroidView. */
  private static final String VIEW_FACTORY_HOLDER_CLASS_NAME =
      "androidx.compose.ui.viewinterop.ViewFactoryHolder";

  protected final int id;
  @Nullable protected final Integer parentId;

  // Created lazily, because many views are leafs.
  protected @MonotonicNonNull List<Integer> childIds;

  // This field is set to a non-null value after construction.
  private @MonotonicNonNull WindowHierarchyElement windowElement;

  @Nullable protected final CharSequence packageName;
  @Nullable protected final CharSequence className;
  @Nullable protected final CharSequence accessibilityClassName;
  private ViewHierarchyElementOrigin origin;
  @Nullable protected final String resourceName;
  @Nullable protected final CharSequence testTag;
  @Nullable protected final SpannableString contentDescription;
  @Nullable protected final SpannableString text;
  @Nullable protected final SpannableString stateDescription;
  protected final boolean isImportantForAccessibility;
  @Nullable protected final Integer importantForAccessibility;
  @Nullable protected final Boolean visibleToUser;
  protected final boolean clickable;
  protected final boolean longClickable;
  protected final boolean contextClickable;
  @Nullable protected final Boolean dismissable;
  protected final boolean focusable;
  @Nullable protected final Boolean editable;
  @Nullable protected final Boolean scrollable;
  @Nullable protected final Boolean canScrollForward;
  @Nullable protected final Boolean canScrollBackward;
  @Nullable protected final Boolean checkable;
  @Nullable protected final Boolean checked;
  @Nullable protected final Boolean hasTouchDelegate;
  protected final boolean isScreenReaderFocusable;
  @Nullable protected final Rect boundsInScreen;
  @Nullable protected final Integer nonclippedHeight;
  @Nullable protected final Integer nonclippedWidth;
  @Nullable protected final Float textSize;
  @Nullable protected final Integer textSizeUnit;
  @Nullable protected final Integer textColor;
  @Nullable protected final Integer backgroundDrawableColor;
  @Nullable protected final Integer typefaceStyle;
  protected final boolean enabled;
  @Nullable protected final Integer drawingOrder;
  protected final ImmutableList<ViewHierarchyAction> actionList;
  @Nullable protected final ViewHierarchyCollectionInfo collectionInfo;
  @Nullable protected final ViewHierarchyRangeInfo rangeInfo;
  @Nullable protected final LayoutParams layoutParams;
  @Nullable protected final Boolean isShowingHintText;
  @Nullable protected final SpannableString hintText; // only for TextView
  @Nullable protected final Integer hintTextColor; // only for TextView
  @Nullable protected final Integer linkTextColor; // only for TextView
  @Nullable protected final Float alpha;
  protected final ImmutableList<Rect> textCharacterLocations;
  protected final ImmutableList<Integer> visibleCharacterLocationIndices;
  @Nullable protected final Boolean isHeading; // Whether the view is a heading.

  // Populated only after a hierarchy is constructed
  @Nullable protected Long labeledById;
  @Nullable protected Long accessibilityTraversalBeforeId;
  @Nullable protected Long accessibilityTraversalAfterId;
  protected List<Rect> touchDelegateBounds;

  // A list of identifiers that represents all the superclasses of the corresponding view element.
  protected final List<Integer> superclassViews;

  protected ViewHierarchyElement(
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
      List<? extends ViewHierarchyAction> actionList,
      @Nullable ViewHierarchyCollectionInfo collectionInfo,
      @Nullable ViewHierarchyRangeInfo rangeInfo,
      @Nullable LayoutParams layoutParams,
      @Nullable Boolean isShowingHintText,
      @Nullable SpannableString hintText,
      @Nullable Integer hintTextColor,
      @Nullable Integer linkTextColor,
      @Nullable Float alpha,
      List<Rect> textCharacterLocations,
      List<Integer> visibleCharacterLocationIndices,
      @Nullable Boolean isHeading) {
    this.id = id;
    this.parentId = parentId;
    if (!childIds.isEmpty()) {
      this.childIds = new ArrayList<>(childIds.size());
      this.childIds.addAll(childIds);
    }
    this.packageName = packageName;
    this.className = className;
    this.accessibilityClassName = accessibilityClassName;
    this.origin = origin;
    this.resourceName = resourceName;
    this.testTag = testTag;
    this.contentDescription = contentDescription;
    this.text = text;
    this.stateDescription = stateDescription;
    this.isImportantForAccessibility = isImportantForAccessibility;
    this.importantForAccessibility = importantForAccessibility;
    this.visibleToUser = visibleToUser;
    this.clickable = clickable;
    this.longClickable = longClickable;
    this.contextClickable = contextClickable;
    this.dismissable = dismissable;
    this.focusable = focusable;
    this.editable = editable;
    this.scrollable = scrollable;
    this.canScrollForward = canScrollForward;
    this.canScrollBackward = canScrollBackward;
    this.checkable = checkable;
    this.checked = checked;
    this.hasTouchDelegate = hasTouchDelegate;
    this.isScreenReaderFocusable = isScreenReaderFocusable;
    this.touchDelegateBounds = touchDelegateBounds;
    this.boundsInScreen = boundsInScreen;
    this.nonclippedHeight = nonclippedHeight;
    this.nonclippedWidth = nonclippedWidth;
    this.textSize = textSize;
    this.textSizeUnit = textSizeUnit;
    this.textColor = textColor;
    this.backgroundDrawableColor = backgroundDrawableColor;
    this.typefaceStyle = typefaceStyle;
    this.enabled = enabled;
    this.labeledById = labeledById;
    this.accessibilityTraversalBeforeId = accessibilityTraversalBeforeId;
    this.accessibilityTraversalAfterId = accessibilityTraversalAfterId;
    this.drawingOrder = drawingOrder;
    this.superclassViews = superclassViews;
    if (actionList != null && !actionList.isEmpty()) {
      this.actionList = ImmutableList.copyOf(actionList);
    } else {
      this.actionList = ImmutableList.of();
    }
    this.collectionInfo = collectionInfo;
    this.rangeInfo = rangeInfo;
    this.layoutParams = layoutParams;
    this.isShowingHintText = isShowingHintText;
    this.hintText = hintText;
    this.hintTextColor = hintTextColor;
    this.linkTextColor = linkTextColor;
    this.alpha = alpha;
    this.textCharacterLocations = ImmutableList.copyOf(textCharacterLocations);
    this.visibleCharacterLocationIndices = ImmutableList.copyOf(visibleCharacterLocationIndices);
    this.isHeading = isHeading;
  }

  ViewHierarchyElement(ViewHierarchyElementProto proto) {
    checkNotNull(proto);

    // Bookkeeping
    this.id = proto.getId();
    this.parentId = (proto.getParentId() != -1) ? proto.getParentId() : null;
    if (proto.getChildIdsCount() > 0) {
      this.childIds = new ArrayList<>(proto.getChildIdsCount());
      this.childIds.addAll(proto.getChildIdsList());
    }

    packageName = proto.hasPackageName() ? proto.getPackageName() : null;
    className = proto.hasClassName() ? proto.getClassName() : null;
    accessibilityClassName =
        proto.hasAccessibilityClassName() ? proto.getAccessibilityClassName() : null;
    resourceName = proto.hasResourceName() ? proto.getResourceName() : null;
    testTag = proto.hasTestTag() ? proto.getTestTag() : null;
    contentDescription =
        proto.hasContentDescription() ? new SpannableString(proto.getContentDescription()) : null;
    text = proto.hasText() ? new SpannableString(proto.getText()) : null;
    stateDescription =
        proto.hasStateDescription() ? new SpannableString(proto.getStateDescription()) : null;
    isImportantForAccessibility = proto.getImportantForAccessibility();
    importantForAccessibility =
        proto.hasImportantForAccessibilityMode() ? proto.getImportantForAccessibilityMode() : null;
    visibleToUser = proto.hasVisibleToUser() ? proto.getVisibleToUser() : null;
    clickable = proto.getClickable();
    longClickable = proto.getLongClickable();
    contextClickable = proto.getContextClickable();
    dismissable = proto.getDismissable();
    focusable = proto.getFocusable();
    editable = proto.hasEditable() ? proto.getEditable() : null;
    scrollable = proto.hasScrollable() ? proto.getScrollable() : null;
    canScrollForward = proto.hasCanScrollForward() ? proto.getCanScrollForward() : null;
    canScrollBackward = proto.hasCanScrollBackward() ? proto.getCanScrollBackward() : null;
    checkable = proto.hasCheckable() ? proto.getCheckable() : null;
    checked = proto.hasChecked() ? proto.getChecked() : null;
    hasTouchDelegate = proto.hasHasTouchDelegate() ? proto.getHasTouchDelegate() : null;
    isScreenReaderFocusable = proto.getScreenReaderFocusable();
    if (proto.getTouchDelegateBoundsCount() > 0) {
      ImmutableList.Builder<Rect> builder = ImmutableList.<Rect>builder();
      for (int i = 0; i < proto.getTouchDelegateBoundsCount(); ++i) {
        builder.add(new Rect(proto.getTouchDelegateBounds(i)));
      }
      touchDelegateBounds = builder.build();
    } else {
      touchDelegateBounds = ImmutableList.of();
    }
    boundsInScreen = proto.hasBoundsInScreen() ? new Rect(proto.getBoundsInScreen()) : null;
    nonclippedHeight = proto.hasNonclippedHeight() ? proto.getNonclippedHeight() : null;
    nonclippedWidth = proto.hasNonclippedWidth() ? proto.getNonclippedWidth() : null;
    textSize = proto.hasTextSize() ? proto.getTextSize() : null;
    textSizeUnit = proto.hasTextSizeUnit() ? proto.getTextSizeUnit() : null;
    textColor = proto.hasTextColor() ? proto.getTextColor() : null;
    backgroundDrawableColor =
        proto.hasBackgroundDrawableColor() ? proto.getBackgroundDrawableColor() : null;
    typefaceStyle = proto.hasTypefaceStyle() ? proto.getTypefaceStyle() : null;
    enabled = proto.getEnabled();
    labeledById = proto.hasLabeledById() ? proto.getLabeledById() : null;
    accessibilityTraversalBeforeId =
        proto.hasAccessibilityTraversalBeforeId()
            ? proto.getAccessibilityTraversalBeforeId()
            : null;
    accessibilityTraversalAfterId =
        proto.hasAccessibilityTraversalAfterId() ? proto.getAccessibilityTraversalAfterId() : null;
    superclassViews = proto.getSuperclassesList();
    drawingOrder = proto.hasDrawingOrder() ? proto.getDrawingOrder() : null;
    ImmutableList.Builder<ViewHierarchyAction> actionBuilder = new ImmutableList.Builder<>();
    for (ViewHierarchyActionProto actionProto : proto.getActionsList()) {
      actionBuilder.add(new ViewHierarchyAction(actionProto));
    }
    actionList = actionBuilder.build();
    collectionInfo =
        proto.hasCollectionInfo()
            ? new ViewHierarchyCollectionInfo(proto.getCollectionInfo())
            : null;
    rangeInfo = proto.hasRangeInfo() ? new ViewHierarchyRangeInfo(proto.getRangeInfo()) : null;
    layoutParams = proto.hasLayoutParams() ? new LayoutParams(proto.getLayoutParams()) : null;
    isShowingHintText = proto.hasIsShowingHintText() ? proto.getIsShowingHintText() : null;
    hintText = proto.hasHintText() ? new SpannableString(proto.getHintText()) : null;
    hintTextColor = proto.hasHintTextColor() ? proto.getHintTextColor() : null;
    linkTextColor = proto.hasLinkTextColor() ? proto.getLinkTextColor() : null;
    alpha = proto.hasAlpha() ? proto.getAlpha() : null;
    ImmutableList.Builder<Rect> characterLocations = ImmutableList.<Rect>builder();
    for (RectProto rectProto : proto.getTextCharacterLocationsList()) {
      characterLocations.add(new Rect(rectProto));
    }
    textCharacterLocations = characterLocations.build();
    ImmutableList.Builder<Integer> characterLocationIndices = ImmutableList.<Integer>builder();
    for (int i = 0; i < proto.getVisibleCharacterLocationIndicesCount(); ++i) {
      characterLocationIndices.add(proto.getVisibleCharacterLocationIndices(i));
    }
    visibleCharacterLocationIndices = characterLocationIndices.build();
    isHeading = proto.hasIsHeading() ? proto.getIsHeading() : null;

    // The origin cannot be determined without the element's parents, so it will be set later.
    origin = ViewHierarchyElementOrigin.UNKNOWN;
  }

  /**
   * Returns the value uniquely identifying this element within the context of its containing {@link
   * WindowHierarchyElement}.
   */
  @Pure
  public int getId() {
    return id;
  }

  /**
   * @return a value uniquely representing this {@link ViewHierarchyElement} and its containing
   *     {@link WindowHierarchyElement} in the context of its containing {@link
   *     AccessibilityHierarchy}.
   */
  public long getCondensedUniqueId() {
    return (((long) getWindow().getId() << 32) | getId());
  }

  /**
   * @return The parent {@link ViewHierarchyElement} of this view, or {@code null} if this is a root
   *     view.
   * @see android.view.accessibility.AccessibilityNodeInfo#getParent()
   * @see android.view.View#getParent()
   */
  @Pure
  @Nullable
  public ViewHierarchyElement getParentView() {
    Integer parentIdtmp = parentId;
    return (parentIdtmp != null) ? getWindow().getViewById(parentIdtmp) : null;
  }

  /**
   * @return The number of child {@link ViewHierarchyElement}s rooted at this view
   * @see android.view.accessibility.AccessibilityNodeInfo#getChildCount()
   * @see android.view.ViewGroup#getChildCount()
   */
  public int getChildViewCount() {
    return (childIds == null) ? 0 : childIds.size();
  }

  /**
   * @param atIndex The index of the child {@link ViewHierarchyElement} to obtain. Must be &ge 0 and
   *     &lt {@link #getChildViewCount()}.
   * @return The requested child, or {@code null} if no such child exists at the given {@code
   *     atIndex}
   * @throws NoSuchElementException if {@code atIndex} is less than 0 or greater than {@code
   *     getChildViewCount() - 1}
   */
  public ViewHierarchyElement getChildView(int atIndex) {
    if ((atIndex < 0) || (childIds == null) || (atIndex >= childIds.size())) {
      throw new NoSuchElementException();
    }
    return getWindow().getViewById(childIds.get(atIndex));
  }

  /**
   * @return an unmodifiable {@link List} containing this {@link ViewHierarchyElement} and any
   *     descendants, direct or indirect, in depth-first ordering.
   */
  public List<? extends ViewHierarchyElement> getSelfAndAllDescendants() {
    List<ViewHierarchyElement> listToPopulate = new ArrayList<>();
    listToPopulate.add(this);
    for (int i = 0; i < getChildViewCount(); ++i) {
      listToPopulate.addAll(getChildView(i).getSelfAndAllDescendants());
    }

    return Collections.unmodifiableList(listToPopulate);
  }

  /**
   * @return The containing {@link WindowHierarchyElement} of this view.
   */
  public WindowHierarchyElement getWindow() {

    // The type is explicit because the @MonotonicNonNull field is not read as @Nullable.
    return Preconditions
        .<@org.checkerframework.checker.nullness.qual.Nullable WindowHierarchyElement>checkNotNull(
            windowElement);
  }

  /**
   * @return The package name to which this view belongs, or {@code null} if one cannot be
   *     determined
   * @see android.view.accessibility.AccessibilityNodeInfo#getPackageName()
   * @see android.content.Context#getPackageName()
   */
  @Pure
  @Nullable
  public CharSequence getPackageName() {
    return packageName;
  }

  /**
   * @return The class name to which this view belongs, or {@code null} if one cannot be determined
   * @see android.view.accessibility.AccessibilityNodeInfo#getPackageName()
   * @see android.view.View#getClass()
   */
  @Pure
  @Nullable
  public CharSequence getClassName() {
    return className;
  }

  /**
   * @return The view id's associated resource name, or {@code null} if one cannot be determined or
   *     is not available
   * @see android.view.accessibility.AccessibilityNodeInfo#getViewIdResourceName()
   * @see android.view.View#getId()
   * @see android.content.res.Resources#getResourceName(int)
   */
  @Pure
  @Nullable
  public String getResourceName() {
    return resourceName;
  }

  /**
   * Gets the Compose testTag.
   *
   * @see androidx.compose.ui.Modifier#testTag(String)
   */
  @Pure
  @Nullable
  public CharSequence getTestTag() {
    return testTag;
  }

  /**
   * Check if the {@link android.view.View} this element represents matches a particular class using
   * its class name and accessibility class name if available.
   *
   * @param referenceClassName the name of the class to check against the class of this element.
   * @return true if the {@code android.view.View} this element represents is an instance of the
   *     class whose name is {@code referenceClassName}. False if it does not.
   */
  public boolean checkInstanceOf(String referenceClassName) {
    AccessibilityHierarchy hierarchy = getWindow().getAccessibilityHierarchy();
    Integer id = hierarchy.getViewElementClassNames().getIdentifierForClassName(referenceClassName);
    if (id == null) {
      return false;
    }
    return superclassViews.contains(id);
  }

  /**
   * Check if the {@link android.view.View} this element represents matches one of the classes.
   *
   * @param referenceClassNameList the list of names of classes to check against the class of this
   *     element.
   * @return true if the {@code android.view.View} this element represents is an instance of at
   *     least one of the class names in {@code referenceClassNameList}. False if it does not.
   */
  public boolean checkInstanceOfAny(List<String> referenceClassNameList) {
    for (String referenceClassName : referenceClassNameList) {
      if (checkInstanceOf(referenceClassName)) {
        return true;
      }
    }
    return false;
  }

  /**
   * @return This view's content description, or {@code null} if one is not present
   * @see android.view.accessibility.AccessibilityNodeInfo#getContentDescription()
   * @see android.view.View#getContentDescription()
   */
  @Pure
  @Nullable
  public SpannableString getContentDescription() {
    return contentDescription;
  }

  /**
   * Indicates whether the element is important for accessibility and would be reported to
   * accessibility services.
   *
   * <p>For an {@link android.view.View}, this importance is derived from the view's mode ({@link
   * #getImportantForAccessibility()}) and those of its ancestors. The way in which it is computed
   * is described in {@link android.view.View#isImportantForAccessibility()}.
   *
   * @see android.view.View#isImportantForAccessibility()
   */
  @Pure
  public boolean isImportantForAccessibility() {
    return isImportantForAccessibility;
  }

  /**
   * Indicates the mode for determining whether the element is important for accessibility.
   *
   * <p>The method {@link #isImportantForAccessibility()} returns the importance of the element that
   * was derived from the mode on this element and its ancestors.
   *
   * @return The mode for determining whether a view is important for accessibility, one of {@link
   *     android.view.View#IMPORTANT_FOR_ACCESSIBILITY_AUTO}, {@link
   *     android.view.View#IMPORTANT_FOR_ACCESSIBILITY_YES}, {@link
   *     android.view.View#IMPORTANT_FOR_ACCESSIBILITY_NO}, {@link
   *     android.view.View#IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS}, or {@code null} if the
   *     mode is not known.
   * @see android.view.View#getImportantForAccessibility()
   */
  @Pure
  @Nullable
  public Integer getImportantForAccessibility() {
    return importantForAccessibility;
  }

  /**
   * @return This view's text content, or {@code null} if none is present
   * @see android.view.accessibility.AccessibilityNodeInfo#getText()
   * @see android.widget.TextView#getText()
   * @see android.widget.TextView#getHint()
   */
  @Pure
  @Nullable
  public SpannableString getText() {
    return text;
  }

  /**
   * Returns the View's state description.
   *
   * @see android.view.getStateDescription()
   * @see android.view.accessibility.AccessibilityNodeInfo#getStateDescription()
   */
  @Pure
  @Nullable
  public SpannableString getStateDescription() {
    return stateDescription;
  }

  /**
   * @return {@link Boolean#TRUE} if the element is visible to the user, {@link Boolean#FALSE} if
   *     not, or {@code null} if this cannot be determined.
   * @see android.view.accessibility.AccessibilityNodeInfo#isVisibleToUser()
   */
  @Pure
  @Nullable
  public Boolean isVisibleToUser() {
    return visibleToUser;
  }

  /**
   * Indicates whether this view reports that it reacts to click events or not.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#isClickable()
   * @see android.view.View#isClickable()
   */
  @Pure
  public boolean isClickable() {
    return clickable;
  }

  /**
   * Indicates whether this view reports that it reacts to long click events or not.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#isLongClickable()
   * @see android.view.View#isLongClickable()
   */
  @Pure
  public boolean isLongClickable() {
    return longClickable;
  }

  /**
   * Indicates whether this view reports that it reacts to context click events or not.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#isContextClickable()
   * @see android.view.View#isContextClickable()
   */
  @Pure
  public boolean isContextClickable() {
    return contextClickable;
  }

  /**
   * Indicates whether this view reports that it is dismissable or not.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#isDismissable()
   */
  @Pure
  @Nullable
  public Boolean isDismissable() {
    return dismissable;
  }

  /**
   * Indicates whether this view reports that it is currently able to take focus.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#isFocusable()
   * @see android.view.View#isFocusable()
   */
  @Pure
  public boolean isFocusable() {
    return focusable;
  }

  /**
   * @return {@link Boolean#TRUE} if the element is editable, {@link Boolean#FALSE} if not, or
   *     {@code null} if this cannot be determined.
   */
  @Pure
  @Nullable
  public Boolean isEditable() {
    return editable;
  }

  /**
   * @return {@link Boolean#TRUE} if the element is potentially scrollable or indicated as a
   *     scrollable container, {@link Boolean#FALSE} if not, or {@code null} if this cannot be
   *     determined. Scrollable in this context refers only to a element's potential for being
   *     scrolled, and doesn't indicate if the container holds enough wrapped content to scroll. To
   *     determine if an element is actually scrollable based on contents use {@link
   *     #canScrollForward} or {@link #canScrollBackward}.
   */
  @Pure
  @Nullable
  public Boolean isScrollable() {
    return scrollable;
  }

  /**
   * @return {@link Boolean#TRUE} if the element is scrollable in the "forward" direction, typically
   *     meaning either vertically downward or horizontally to the right (in left-to-right locales),
   *     {@link Boolean#FALSE} if not, or {@code null} if this cannot be determined.
   */
  @Pure
  @Nullable
  public Boolean canScrollForward() {
    return canScrollForward;
  }

  /**
   * @return {@link Boolean#TRUE} if the element is scrollable in the "backward" direction,
   *     typically meaning either vertically downward or horizontally to the right (in left-to-right
   *     locales), {@link Boolean#FALSE} if not, or {@code null} if this cannot be determined.
   */
  @Pure
  @Nullable
  public Boolean canScrollBackward() {
    return canScrollBackward;
  }

  /**
   * @return {@link Boolean#TRUE} if the element is checkable, {@link Boolean#FALSE} if not, or
   *     {@code null} if this cannot be determined.
   */
  @Pure
  @Nullable
  public Boolean isCheckable() {
    return checkable;
  }

  /**
   * @return {@link Boolean#TRUE} if the element is checked, {@link Boolean#FALSE} if not, or {@code
   *     null} if this cannot be determined.
   */
  @Pure
  @Nullable
  public Boolean isChecked() {
    return checked;
  }

  /**
   * Returns {@link Boolean#TRUE} if the element has a {@link android.view.TouchDelegate}, {@link
   * Boolean#FALSE} if not, or {@code null} if this cannot be determined. This indicates only that
   * this element may be responsible for delegating its touches to another element.
   */
  @Pure
  @Nullable
  public Boolean hasTouchDelegate() {
    return hasTouchDelegate;
  }

  /**
   * Returns whether the view should be treated as a focusable unit by screenreaders.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#isScreenReaderFocusable()
   * @see android.view.View#isScreenReaderFocusable()
   */
  @Pure
  public boolean isScreenReaderFocusable() {
    return isScreenReaderFocusable;
  }

  /**
   * Returns a list of the touchable bounds of this element if rectangular {@link
   * android.view.TouchDelegate}s are used to modify this delegatee's hit region from another
   * delegating element.
   *
   * <p>NOTE: This is distinct from {@link #hasTouchDelegate()}, that indicates whether the element
   * may be a delegator of touches.
   */
  public List<Rect> getTouchDelegateBounds() {
    return touchDelegateBounds;
  }

  /**
   * Returns a list of screen-coordinates for each visible character in the text obtained from
   * {@code getText()}.
   *
   * <p>This list contains {@link Rect} objects representing the bounding boxes of only the
   * characters that are currently visible on the screen. As such, the size of this list may be
   * smaller than the total number of characters in the text.
   *
   * <p>To map each {@link Rect} to its corresponding character, this method should be used in
   * conjunction with {@link #getVisibleCharacterLocationIndices()}. The {@link Rect} at a specific
   * index in this list corresponds to the character whose index in the full text is at the same
   * index in the list from {@link #getVisibleCharacterLocationIndices()}.
   *
   * @see #getVisibleCharacterLocationIndices()
   * @see #getText()
   */
  @Pure
  public List<Rect> getTextCharacterLocations() {
    return textCharacterLocations;
  }

  /**
   * Returns a list of indices of the visible characters within the text from {@code getText()}.
   *
   * <p>Each integer in this list is an index that points to a character in the full text string
   * obtained from {@code getText()}. This list serves as a map to correlate the visible characters'
   * locations with the characters themselves.
   *
   * <p>For example, to find the location of the character at index `i` in the list returned by this
   * method, you would retrieve the {@link Rect} at the same index `i` from the list returned by
   * {@link #getTextCharacterLocations()}.
   *
   * @see #getTextCharacterLocations()
   * @see #getText()
   */
  @Pure
  public List<Integer> getVisibleCharacterLocationIndices() {
    return visibleCharacterLocationIndices;
  }

  /**
   * Retrieves the visible bounds of this element in absolute screen coordinates.
   *
   * <p>NOTE: This method provides dimensions that may be reduced in size due to clipping effects
   * from parent elements. To determine nonclipped dimensions, consider using {@link
   * #getNonclippedHeight()} and {@link #getNonclippedWidth}.
   *
   * @return the view's bounds, or {@link Rect#EMPTY} if the view's bounds are unavailable, such as
   *     when it is positioned off-screen.
   * @see android.view.accessibility.AccessibilityNodeInfo#getBoundsInScreen(android.graphics.Rect)
   * @see android.view.View#getGlobalVisibleRect(android.graphics.Rect)
   */
  @Pure
  public Rect getBoundsInScreen() {
    return (boundsInScreen != null) ? boundsInScreen : Rect.EMPTY;
  }

  /**
   * @return the height of this element (in raw pixels) not taking into account clipping effects
   *     applied by parent elements.
   * @see android.view.View#getHeight()
   */
  @Pure
  @Nullable
  public Integer getNonclippedHeight() {
    return nonclippedHeight;
  }

  /**
   * @return the width of this element (in raw pixels) not taking into account clipping effects
   *     applied by parent elements.
   * @see android.view.View#getWidth()
   */
  @Pure
  @Nullable
  public Integer getNonclippedWidth() {
    return nonclippedWidth;
  }

  /**
   * @return The size (in raw pixels) of the default text appearing in this view, or {@code null} if
   *     this cannot be determined
   * @see android.widget.TextView#getTextSize()
   */
  @Pure
  @Nullable
  public Float getTextSize() {
    return textSize;
  }

  /**
   * @return the dimension type of the text size unit originally defined.
   * @see android.util.TypedValue#TYPE_DIMENSION
   */
  @Pure
  @Nullable
  public Integer getTextSizeUnit() {
    return textSizeUnit;
  }

  /**
   * @return The color of the default text appearing in this view, or {@code null} if this cannot be
   *     determined
   * @see android.widget.TextView#getCurrentTextColor()
   */
  @Pure
  @Nullable
  public Integer getTextColor() {
    return textColor;
  }

  /**
   * @return The color of this View's background drawable, or {@code null} if the view does not have
   *     a {@link android.graphics.drawable.ColorDrawable} background
   * @see android.view.View#getBackground()
   * @see android.graphics.drawable.ColorDrawable#getColor()
   */
  @Pure
  @Nullable
  public Integer getBackgroundDrawableColor() {
    return backgroundDrawableColor;
  }

  /**
   * Returns The style attributes of the {@link android.graphics.Typeface} of the default text
   * appearing in this view, or @code null} if this cannot be determined.
   *
   * @see android.widget.TextView#getTypeface()
   * @see android.graphics.Typeface#getStyle()
   * @see android.graphics.Typeface#NORMAL
   * @see android.graphics.Typeface#BOLD
   * @see android.graphics.Typeface#ITALIC
   * @see android.graphics.Typeface#BOLD_ITALIC
   */
  @Pure
  @Nullable
  public Integer getTypefaceStyle() {
    return typefaceStyle;
  }

  /**
   * Returns the enabled status for this view.
   *
   * @see android.view.View#isEnabled()
   * @see android.view.accessibility.AccessibilityNodeInfo#isEnabled()
   */
  @Pure
  public boolean isEnabled() {
    return enabled;
  }

  /**
   * @return The class name as reported to accessibility services, or {@code null} if this cannot be
   *     determined
   *     <p>NOTE: Unavailable for instances originally created from a {@link android.view.View} on
   *     API < 23.
   * @see android.view.accessibility.AccessibilityNodeInfo#getClassName()
   */
  @Pure
  @Nullable
  public CharSequence getAccessibilityClassName() {
    return accessibilityClassName;
  }

  /** Returns the type of node from which the element was originally constructed. */
  public ViewHierarchyElementOrigin getOrigin() {
    return origin;
  }

  /**
   * Computes and sets the origin of the element. This is used when the origin cannot be determined
   * during construction of the instance.
   */
  /* package */ void computeAndSetOrigin() {
    this.origin = computeOrigin(getClassName(), getParentView());
  }

  /**
   * Returns the {@link ViewHierarchyElement} which acts as a label for this element, or {@code
   * null} if this element is not labeled by another
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#getLabeledBy()
   * @see android.view.accessibility.AccessibilityNodeInfo#getLabelFor()
   * @see android.view.View#getLabelFor()
   */
  @Nullable
  public ViewHierarchyElement getLabeledBy() {
    return getViewHierarchyElementById(labeledById);
  }

  /**
   * @return a view before which this one is visited in accessibility traversal
   * @see android.view.accessibility.AccessibilityNodeInfo#getTraversalBefore()
   * @see android.view.View#getAccessibilityTraversalBefore()
   */
  @Nullable
  public ViewHierarchyElement getAccessibilityTraversalBefore() {
    return getViewHierarchyElementById(accessibilityTraversalBeforeId);
  }

  /**
   * @return a view after which this one is visited in accessibility traversal
   * @see android.view.accessibility.AccessibilityNodeInfo#getTraversalAfter()
   * @see android.view.View#getAccessibilityTraversalAfter()
   */
  @Nullable
  public ViewHierarchyElement getAccessibilityTraversalAfter() {
    return getViewHierarchyElementById(accessibilityTraversalAfterId);
  }

  /**
   * Returns this element's drawing order within its parent, or {@code null} if the element's
   * drawing order is not available.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#getDrawingOrder()
   */
  @Pure
  @Nullable
  public Integer getDrawingOrder() {
    return drawingOrder;
  }

  /**
   * Returns how the element wants to be laid out in its parent, or {@code null} if the info is not
   * available.
   *
   * @see android.view.ViewGroup.LayoutParams
   */
  @Pure
  @Nullable
  public LayoutParams getLayoutParams() {
    return layoutParams;
  }

  /**
   * Returns {@code true} if this element is showing hint text, or {@code null} if the info is not
   * available.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#isShowingHintText()
   */
  @Pure
  @Nullable
  public Boolean isShowingHintText() {
    return isShowingHintText;
  }

  /**
   * Returns the hint that is displayed when this view is a TextView and the text of the TextView is
   * empty, or {@code null} if the view is not a TextView, or if the info in not available.
   *
   * @see android.widget.TextView#getHint()
   */
  @Pure
  @Nullable
  public SpannableString getHintText() {
    return hintText;
  }

  /**
   * Returns the current color selected to paint the hint text, or {@code null} if this cannot be
   * determined.
   *
   * @see android.widget.TextView#getCurrentHintTextColor()
   */
  @Pure
  @Nullable
  public Integer getHintTextColor() {
    return hintTextColor;
  }

  /**
   * Returns the current color for link text in this view, or {@code null} if this cannot be
   * determined.
   *
   * @see android.widget.TextView#getLinkTextColors()
   */
  @Pure
  @Nullable
  public Integer getLinkTextColor() {
    return linkTextColor;
  }

  /**
   * Returns the opacity of the view, or {@code null} if this cannot be determined.
   *
   * @see android.view.View#getAlpha()
   */
  @Pure
  @Nullable
  public Float getAlpha() {
    return alpha;
  }

  /**
   * Returns whether the element is a heading.
   *
   * @see android.view.accessibility.AccessibilityNodeInfo#isHeading()
   * @see android.view.View#isAccessibilityHeading()
   */
  @Pure
  @Nullable
  public Boolean isHeading() {
    return isHeading;
  }

  /**
   * Returns {@code true} if this element {@link #isVisibleToUser} and its visible bounds are
   * adjacent to the scrollable edge of a scrollable container. This would indicate that the element
   * may be partially obscured by the container.
   */
  public boolean isAgainstScrollableEdge() {
    return Objects.equals(isVisibleToUser(), true) && isAgaistScrollableEdgeOfAncestor(this);
  }

  /**
   * See if this element is:
   *
   * <ol>
   *   <li>At the top edge of a scrollable container that can scroll upward
   *   <li>At the bottom edge of a scrollable container that can scroll downward
   *   <li>At the left edge of a scrollable container that can scroll left, or
   *   <li>At the right edge of a scrollable container that can be scroll right.
   * </ol>
   *
   * <p>For elements constructed from Views, the specific scrollable actions are not known so the
   * result my be true even if the element is not at a scrollable edge.
   */

  private boolean isAgaistScrollableEdgeOfAncestor(ViewHierarchyElement view) {
    ViewHierarchyElement ancestor = view.getParentView();
    if (ancestor == null) {
      return false;
    }

    Rect scrollableBounds = ancestor.getBoundsInScreen();
    Rect descendantBounds = this.getBoundsInScreen();
    if (ancestor.getActionList().isEmpty()) {
      if ((Objects.equals(ancestor.canScrollBackward(), true)
              && ((descendantBounds.getTop() <= scrollableBounds.getTop())
                  || (descendantBounds.getLeft() <= scrollableBounds.getLeft())))
          || (Objects.equals(ancestor.canScrollForward(), true)
              && ((descendantBounds.getBottom() >= scrollableBounds.getBottom())
                  || (descendantBounds.getRight() >= scrollableBounds.getRight())))) {
        return true;
      }
    } else {
      ImmutableList<Integer> ancestorActionIds =
          ancestor.getActionList().stream()
              .map(ViewHierarchyAction::getActionId)
              .collect(toImmutableList());
      if ((ancestorActionIds.contains(ViewHierarchyAction.ACTION_SCROLL_UP_ID)
              && (descendantBounds.getTop() <= scrollableBounds.getTop()))
          || (ancestorActionIds.contains(ViewHierarchyAction.ACTION_SCROLL_DOWN_ID)
              && (descendantBounds.getBottom() >= scrollableBounds.getBottom()))
          || (ancestorActionIds.contains(ViewHierarchyAction.ACTION_SCROLL_LEFT_ID)
              && (descendantBounds.getLeft() <= scrollableBounds.getLeft()))
          || (ancestorActionIds.contains(ViewHierarchyAction.ACTION_SCROLL_RIGHT_ID)
              && (descendantBounds.getRight() >= scrollableBounds.getRight()))) {
        return true;
      }
    }

    // Recurse for ancestors.
    return isAgaistScrollableEdgeOfAncestor(ancestor);
  }

  @Override
  public int hashCode() {
    return getId();
  }

  @Override
  public boolean equals(@Nullable Object object) {
    if (object == this) {
      return true;
    }
    if (!(object instanceof ViewHierarchyElement)) {
      return false;
    }

    ViewHierarchyElement element = (ViewHierarchyElement) object;
    if (!propertiesEquals((ViewHierarchyElement) object)) {
      return false;
    }
    for (int i = 0; i < getChildViewCount(); i++) {
      if (!getChildView(i).equals(element.getChildView(i))) {
        return false;
      }
    }
    return true;
  }

  // For debugging
  @Override
  public String toString() {
    StringBuilder sb = new StringBuilder("[ViewHierarchyElement");
    if (!TextUtils.isEmpty(className)) {
      sb.append(" class=").append(className);
    }
    if (!TextUtils.isEmpty(resourceName)) {
      sb.append(" resource=").append(resourceName);
    }
    if (!TextUtils.isEmpty(testTag)) {
      sb.append(" testTag=").append(testTag);
    }
    if (!TextUtils.isEmpty(text)) {
      sb.append(" text=").append(text);
    }
    if (boundsInScreen != null) {
      sb.append(" bounds=").append(boundsInScreen);
    }
    return sb.append("]").toString();
  }

  /**
   * Returns a list of identifiers that represents all the superclasses of the corresponding view
   * element.
   */
  List<Integer> getSuperclassList() {
    return superclassViews;
  }

  /** Add a view class id to superclass list. */
  void addIdToSuperclassViewList(int id) {
    this.superclassViews.add(id);
  }

  /** Returns a list of actions exposed by this view element. */
  @Pure
  public ImmutableList<ViewHierarchyAction> getActionList() {
    return actionList;
  }

  public boolean hasAnyAction(Integer... actionIds) {
    List<Integer> ids = Arrays.asList(actionIds);
    for (ViewHierarchyAction action : getActionList()) {
      if (ids.contains(action.getActionId())) {
        return true;
      }
    }
    return false;
  }

  /** Returns collection information associated with this element, if available */
  @Pure
  @Nullable
  public ViewHierarchyCollectionInfo getCollectionInfo() {
    return collectionInfo;
  }

  /** Returns range information associated with this element, if available */
  @Pure
  @Nullable
  public ViewHierarchyRangeInfo getRangeInfo() {
    return rangeInfo;
  }

  ViewHierarchyElementProto toProto() {
    ViewHierarchyElementProto.Builder builder = ViewHierarchyElementProto.newBuilder();
    // Bookkeeping
    builder.setId(id);
    if (parentId != null) {
      builder.setParentId(parentId);
    }
    if ((childIds != null) && !childIds.isEmpty()) {
      builder.addAllChildIds(childIds);
    }

    // View properties
    if (!TextUtils.isEmpty(packageName)) {
      builder.setPackageName(packageName.toString());
    }
    if (!TextUtils.isEmpty(className)) {
      builder.setClassName(className.toString());
    }
    if (!TextUtils.isEmpty(resourceName)) {
      builder.setResourceName(resourceName);
    }
    if (!TextUtils.isEmpty(testTag)) {
      builder.setTestTag(testTag.toString());
    }
    if (!TextUtils.isEmpty(contentDescription)) {
      builder.setContentDescription(contentDescription.toProto());
    }
    if (!TextUtils.isEmpty(text)) {
      builder.setText(text.toProto());
    }
    if (!TextUtils.isEmpty(stateDescription)) {
      builder.setStateDescription(stateDescription.toProto());
    }
    builder.setImportantForAccessibility(isImportantForAccessibility);
    if (importantForAccessibility != null) {
      builder.setImportantForAccessibilityMode(importantForAccessibility);
    }
    if (visibleToUser != null) {
      builder.setVisibleToUser(visibleToUser);
    }
    builder
        .setClickable(clickable)
        .setLongClickable(longClickable)
        .setContextClickable(contextClickable)
        .setFocusable(focusable)
        .setDismissable(Objects.equals(dismissable, true));
    if (editable != null) {
      builder.setEditable(editable);
    }
    if (scrollable != null) {
      builder.setScrollable(scrollable);
    }
    if (canScrollForward != null) {
      builder.setCanScrollForward(canScrollForward);
    }
    if (canScrollBackward != null) {
      builder.setCanScrollBackward(canScrollBackward);
    }
    if (checkable != null) {
      builder.setCheckable(checkable);
    }
    if (checked != null) {
      builder.setChecked(checked);
    }
    if (hasTouchDelegate != null) {
      builder.setHasTouchDelegate(hasTouchDelegate);
    }
    builder.setScreenReaderFocusable(isScreenReaderFocusable);
    for (Rect bounds : touchDelegateBounds) {
      builder.addTouchDelegateBounds(bounds.toProto());
    }
    if (boundsInScreen != null) {
      builder.setBoundsInScreen(boundsInScreen.toProto());
    }
    if (nonclippedHeight != null) {
      builder.setNonclippedHeight(nonclippedHeight);
    }
    if (nonclippedWidth != null) {
      builder.setNonclippedWidth(nonclippedWidth);
    }
    if (textSize != null) {
      builder.setTextSize(textSize);
    }
    if (textSizeUnit != null) {
      builder.setTextSizeUnit(textSizeUnit);
    }
    if (textColor != null) {
      builder.setTextColor(textColor);
    }
    if (backgroundDrawableColor != null) {
      builder.setBackgroundDrawableColor(backgroundDrawableColor);
    }
    if (typefaceStyle != null) {
      builder.setTypefaceStyle(typefaceStyle);
    }
    builder.setEnabled(enabled);
    if (labeledById != null) {
      builder.setLabeledById(labeledById);
    }
    if (accessibilityClassName != null) {
      builder.setAccessibilityClassName(accessibilityClassName.toString());
    }
    if (accessibilityTraversalBeforeId != null) {
      builder.setAccessibilityTraversalBeforeId(accessibilityTraversalBeforeId);
    }
    if (accessibilityTraversalAfterId != null) {
      builder.setAccessibilityTraversalAfterId(accessibilityTraversalAfterId);
    }
    if (drawingOrder != null) {
      builder.setDrawingOrder(drawingOrder);
    }
    if (layoutParams != null) {
      builder.setLayoutParams(layoutParams.toProto());
    }
    if (isShowingHintText != null) {
      builder.setIsShowingHintText(isShowingHintText);
    }
    if (!TextUtils.isEmpty(hintText)) {
      builder.setHintText(hintText.toProto());
    }
    if (hintTextColor != null) {
      builder.setHintTextColor(hintTextColor);
    }
    if (linkTextColor != null) {
      builder.setLinkTextColor(linkTextColor);
    }
    if (alpha != null) {
      builder.setAlpha(alpha);
    }

    builder.addAllSuperclasses(superclassViews);
    for (ViewHierarchyAction action : actionList) {
      builder.addActions(action.toProto());
    }
    if (collectionInfo != null) {
      builder.setCollectionInfo(collectionInfo.toProto());
    }
    if (rangeInfo != null) {
      builder.setRangeInfo(rangeInfo.toProto());
    }
    for (Rect rect : textCharacterLocations) {
      builder.addTextCharacterLocations(rect.toProto());
    }
    for (Integer element : visibleCharacterLocationIndices) {
      builder.addVisibleCharacterLocationIndices(element);
    }
    if (isHeading != null) {
      builder.setIsHeading(isHeading);
    }
    return builder.build();
  }

  /** Set the containing {@link WindowHierarchyElement} of this view. */
  void setWindow(WindowHierarchyElement window) {
    this.windowElement = window;
  }

  /**
   * @param child The child {@link ViewHierarchyElement} to add as a child of this view
   */
  void addChild(ViewHierarchyElement child) {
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
  void setLabeledBy(ViewHierarchyElement labelingElement) {
    labeledById = (labelingElement != null) ? labelingElement.getCondensedUniqueId() : null;
  }

  /**
   * Sets a view before which this one is visited in accessibility traversal. A screen-reader must
   * visit the content of this view before the content of the one it precedes.
   */
  void setAccessibilityTraversalBefore(ViewHierarchyElement element) {
    accessibilityTraversalBeforeId = element.getCondensedUniqueId();
  }

  /**
   * Sets a view after which this one is visited in accessibility traversal. A screen-reader must
   * visit the content of the other view before the content of this one.
   */
  void setAccessibilityTraversalAfter(ViewHierarchyElement element) {
    accessibilityTraversalAfterId = element.getCondensedUniqueId();
  }

  /**
   * Adds a Rect to this element's list of {@code TouchDelegate} hit-Rect bounds, indicating it may
   * receive touches via another element within these bounds.
   *
   * <p>NOTE: This should be invoked only on instances from an AccessibilityHierarchy built from
   * {@link android.view.accessibility.AccessibilityNodeInfo}. Hierarchies built from other
   * structures expect this field to be Immutable after construction.
   */
  void addTouchDelegateBounds(Rect bounds) {
    touchDelegateBounds.add(bounds);
  }

  @Nullable
  private ViewHierarchyElement getViewHierarchyElementById(@Nullable Long id) {
    return (id != null) ? getWindow().getAccessibilityHierarchy().getViewById(id) : null;
  }

  /** Determines the type of content that produced a ViewHierarchyElement. */
  protected static ViewHierarchyElementOrigin computeOrigin(
      @Nullable CharSequence className, @Nullable ViewHierarchyElement parent) {
    if ((parent == null) || TextUtils.equals(className, VIEW_FACTORY_HOLDER_CLASS_NAME)) {
      return ViewHierarchyElementOrigin.VIEW;
    }
    CharSequence parentClassName = parent.getClassName();
    if (TextUtils.equals(
        parentClassName, ViewHierarchyElementUtils.ANDROID_COMPOSE_VIEW_CLASS_NAME)) {
      return ViewHierarchyElementOrigin.COMPOSE;
    }
    if (TextUtils.equals(parentClassName, ViewHierarchyElementUtils.FLUTTER_VIEW_CLASS_NAME)) {
      return ViewHierarchyElementOrigin.FLUTTER;
    }
    if (TextUtils.equals(parentClassName, ViewHierarchyElementUtils.WEB_VIEW_CLASS_NAME)) {
      return ViewHierarchyElementOrigin.WEB;
    }
    return parent.getOrigin();
  }

  private boolean propertiesEquals(ViewHierarchyElement element) {
    return (getCondensedUniqueId() == element.getCondensedUniqueId())
        && (getChildViewCount() == element.getChildViewCount())
        && TextUtils.equals(getPackageName(), element.getPackageName())
        && TextUtils.equals(getClassName(), element.getClassName())
        && TextUtils.equals(getResourceName(), element.getResourceName())
        && TextUtils.equals(getTestTag(), element.getTestTag())
        && isImportantForAccessibility() == element.isImportantForAccessibility()
        && Objects.equals(getImportantForAccessibility(), element.getImportantForAccessibility())
        && TextUtils.equals(getContentDescription(), element.getContentDescription())
        && TextUtils.equals(getText(), element.getText())
        && TextUtils.equals(getStateDescription(), element.getStateDescription())
        && Objects.equals(getTextColor(), element.getTextColor())
        && Objects.equals(getBackgroundDrawableColor(), element.getBackgroundDrawableColor())
        && Objects.equals(isVisibleToUser(), element.isVisibleToUser())
        && (isClickable() == element.isClickable())
        && (isLongClickable() == element.isLongClickable())
        && (isContextClickable() == element.isContextClickable())
        && (isFocusable() == element.isFocusable())
        && Objects.equals(isDismissable(), element.isDismissable())
        && Objects.equals(isEditable(), element.isEditable())
        && Objects.equals(isScrollable(), element.isScrollable())
        && Objects.equals(canScrollForward(), element.canScrollForward())
        && Objects.equals(canScrollBackward(), element.canScrollBackward())
        && Objects.equals(isCheckable(), element.isCheckable())
        && Objects.equals(isChecked(), element.isChecked())
        && Objects.equals(hasTouchDelegate(), element.hasTouchDelegate())
        && (isScreenReaderFocusable() == element.isScreenReaderFocusable())
        && Objects.equals(getCollectionInfo(), element.getCollectionInfo())
        && Objects.equals(getRangeInfo(), element.getRangeInfo())
        && Objects.equals(getTouchDelegateBounds(), element.getTouchDelegateBounds())
        && Objects.equals(getBoundsInScreen(), element.getBoundsInScreen())
        && Objects.equals(getNonclippedWidth(), element.getNonclippedWidth())
        && Objects.equals(getNonclippedHeight(), element.getNonclippedHeight())
        && Objects.equals(getTextSize(), element.getTextSize())
        && Objects.equals(getTextSizeUnit(), element.getTextSizeUnit())
        && Objects.equals(getTypefaceStyle(), element.getTypefaceStyle())
        && (isEnabled() == element.isEnabled())
        && condensedUniqueIdEquals(getLabeledBy(), element.getLabeledBy())
        && TextUtils.equals(getAccessibilityClassName(), element.getAccessibilityClassName())
        && condensedUniqueIdEquals(
            getAccessibilityTraversalAfter(), element.getAccessibilityTraversalAfter())
        && condensedUniqueIdEquals(
            getAccessibilityTraversalBefore(), element.getAccessibilityTraversalBefore())
        && Objects.equals(getDrawingOrder(), element.getDrawingOrder())
        && Objects.equals(getLayoutParams(), element.getLayoutParams())
        && Objects.equals(isShowingHintText(), element.isShowingHintText())
        && TextUtils.equals(getHintText(), element.getHintText())
        && Objects.equals(getHintTextColor(), element.getHintTextColor())
        && Objects.equals(getLinkTextColor(), element.getLinkTextColor())
        && Objects.equals(getAlpha(), element.getAlpha())
        && Objects.equals(getTextCharacterLocations(), element.getTextCharacterLocations())
        && Objects.equals(isHeading(), element.isHeading());
  }

  private static boolean condensedUniqueIdEquals(
      @Nullable ViewHierarchyElement ve1, @Nullable ViewHierarchyElement ve2) {
    return (ve1 == null)
        ? (ve2 == null)
        : ((ve2 != null) && (ve1.getCondensedUniqueId() == ve2.getCondensedUniqueId()));
  }
}
