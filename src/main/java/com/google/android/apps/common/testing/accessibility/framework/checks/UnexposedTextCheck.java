package com.google.android.apps.common.testing.accessibility.framework.checks;

import static com.google.android.apps.common.testing.accessibility.framework.ViewHierarchyElementUtils.IMAGE_VIEW_CLASS_NAME;
import static com.google.android.apps.common.testing.accessibility.framework.ViewHierarchyElementUtils.shouldFocusView;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.primitives.Ints.min;
import static java.lang.Math.abs;

import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityHierarchyCheck;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityHierarchyCheckResult;
import com.google.android.apps.common.testing.accessibility.framework.HashMapResultMetadata;
import com.google.android.apps.common.testing.accessibility.framework.HierarchyCheckResultCollection;
import com.google.android.apps.common.testing.accessibility.framework.Parameters;
import com.google.android.apps.common.testing.accessibility.framework.ResultMetadata;
import com.google.android.apps.common.testing.accessibility.framework.ViewHierarchyElementUtils;
import com.google.android.apps.common.testing.accessibility.framework.ocr.OcrResult;
import com.google.android.apps.common.testing.accessibility.framework.ocr.TextComponent;
import com.google.android.apps.common.testing.accessibility.framework.replacements.Rect;
import com.google.android.apps.common.testing.accessibility.framework.replacements.SpannableString;
import com.google.android.apps.common.testing.accessibility.framework.replacements.TextUtils;
import com.google.android.apps.common.testing.accessibility.framework.strings.StringManager;
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchy;
import com.google.android.apps.common.testing.accessibility.framework.uielement.ViewHierarchyElement;
import com.google.android.apps.common.testing.accessibility.framework.uielement.WindowHierarchyElement;
import com.google.common.annotations.Beta;
import com.google.common.base.Ascii;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Iterables;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Checks for text that is visible on screen but not exposed to accessibility services. This check
 * uses Optical Character Recognition (OCR) to identify text rendered on screen, and compares it
 * with the speakable text of UI elements to detect discrepancies. OCR results are provided via a
 * {@link Parameters} object.
 *
 * <p>This check is under development.
 */
@Beta
public class UnexposedTextCheck extends AccessibilityHierarchyCheck {

  /** Result when the view is not visible. */
  public static final int RESULT_ID_NOT_VISIBLE = 1;

  /** Result when the view is not {@code importantForAccessibility} */
  public static final int RESULT_ID_NOT_IMPORTANT_FOR_ACCESSIBILITY = 2;

  /** Result when OCR result is not available. */
  public static final int RESULT_ID_OCR_RESULT_NOT_AVAILABLE = 3;

  /** Result when the view should not be focused by a screen reader. */
  public static final int RESULT_ID_SHOULD_NOT_FOCUS = 4;

  /** Result when the view is a WebView with no children. */
  public static final int RESULT_ID_WEB_CONTENT = 5;

  /** Result when OCR results were detected inside an ImageView. */
  public static final int RESULT_ID_TEXT_DETECTED_IN_IMAGE_VIEW = 6;

  /** Result when no matching OCR results were detected for a focusable view. */
  public static final int RESULT_ID_NO_MATCHING_OCR_TEXT = 7;

  /** Result when OCR results can not match the speakable text of their best matching view. */
  public static final int RESULT_ID_UNEXPOSED_TEXT = 8;

  /** Result when OCR results match multiple views and it is ambiguous which should be used. */
  public static final int RESULT_ID_MULTIPLE_BEST_MATCH_VIEWS = 9;

  /** Result when OCR results were detected inside a SurfaceView. */
  public static final int RESULT_ID_UNEXPOSED_TEXT_IN_SURFACE_VIEW = 10;

  /** Result when multiple unexposed OCR results were detected inside a View. */
  public static final int RESULT_ID_MULTIPLE_UNEXPOSED_TEXTS = 11;

  /** Result when only a single character is identified by OCR but no text is rendered there. */
  public static final int RESULT_ID_SINGLE_OCR_CHARACTER_WITHOUT_TEXT = 12;

  /** Result when the check is not run because the hierarchy is compressed. */
  public static final int RESULT_ID_RUN_ON_COMPRESSED_HIERARCHY = 13;

  private static final String SURFACE_VIEW_CLASS_NAME = "android.view.SurfaceView";

  /**
   * Result metadata key for an OCR result that is not exposed to accessibility services.
   *
   * <p>The value is a {@code String}. Populated in results with type {@link
   * #RESULT_ID_UNEXPOSED_TEXT}.
   */
  public static final String KEY_UNEXPOSED_TEXT = "KEY_UNEXPOSED_TEXT";

  /**
   * Result metadata key for a list of OCR results that are not exposed to accessibility services.
   *
   * <p>The value is a {@code List<String>}. Populated in results with type {@link
   * #RESULT_ID_MULTIPLE_UNEXPOSED_TEXTS}.
   */
  public static final String KEY_UNEXPOSED_TEXTS = "KEY_UNEXPOSED_TEXTS";

  /** Bounds of OCR text within the screen in the form of a flattened Rect. */
  public static final String KEY_OCR_BOUNDS = "KEY_OCR_BOUNDS";

  /**
   * Result metadata key for an OCR result that was detected inside an ImageView.
   *
   * <p>The value is a {@link String}. Populated in results with type {@link
   * #RESULT_ID_TEXT_DETECTED_IN_IMAGE_VIEW}.
   */
  public static final String KEY_TEXT_DETECTED_IN_IMAGE_VIEW = "KEY_TEXT_DETECTED_IN_IMAGE_VIEW";

  /** OCR results with confidence scores not greater than this threshold will be ignored. */
  private static final float CONFIDENCE_FILTER_THRESHOLD = 0.5f;

  /**
   * Maximum edit distance allowed to consider OCR text as matching text derived from character
   * locations.
   */
  private static final int OCR_EDIT_DISTANCE_THRESHOLD = 2;

  /** Minimum OCR text length to check if it matches a substring of speakable text. */
  private static final int MIN_OCR_TEXT_LENGTH_TO_CHECK_SUBSTRING_OF_SPEAKABLE_TEXT_THRESHOLD = 2;

  /**
   * If more than this number of unexposed OCR results are detected within one View, only one
   * warning will be reported for all unexposed OCR results against this View.
   */
  private static final int MERGE_MULTIPLE_UNEXPOSED_OCR_RESULTS_IN_ONE_VIEW_THRESHOLD = 2;

  /**
   * Minimum intersection area ratio between OCR text and its best matching view to consider the OCR
   * text for unexposed text detection.
   */
  private static final float MIN_OCR_INTERSECTION_RATIO = 0.3f;

  private static final ImmutableMap<Integer, String> MESSAGE_IDS =
      ImmutableMap.of(
          RESULT_ID_NOT_VISIBLE,
          "result_message_not_visible",
          RESULT_ID_NOT_IMPORTANT_FOR_ACCESSIBILITY,
          "result_message_not_important_for_accessibility",
          RESULT_ID_WEB_CONTENT,
          "result_message_web_content",
          RESULT_ID_SHOULD_NOT_FOCUS,
          "result_message_should_not_focus",
          RESULT_ID_OCR_RESULT_NOT_AVAILABLE,
          "result_message_ocr_result_not_available",
          RESULT_ID_NO_MATCHING_OCR_TEXT,
          "result_message_no_matching_ocr_results",
          RESULT_ID_MULTIPLE_BEST_MATCH_VIEWS,
          "result_message_multiple_best_match_views",
          RESULT_ID_UNEXPOSED_TEXT_IN_SURFACE_VIEW,
          "result_message_text_detected_in_surface_view",
          RESULT_ID_SINGLE_OCR_CHARACTER_WITHOUT_TEXT,
          "result_message_single_ocr_character_without_text",
          RESULT_ID_RUN_ON_COMPRESSED_HIERARCHY,
          "result_message_run_on_compressed_hierarchy");

  @Override
  @Nullable
  protected String getHelpTopic() {
    return "13566410";
  }

  @Override
  public Category getCategory() {
    return Category.CONTENT_LABELING;
  }

  @Override
  public String getTitleMessage(Locale locale) {
    return StringManager.getString(locale, "check_title_unexposed_text");
  }

  @Override
  public String getMessageForResultData(
      Locale locale, int resultId, @Nullable ResultMetadata metadata) {
    String generated = generateMessageForResultId(locale, resultId);
    if (generated != null) {
      return generated;
    }

    return switch (resultId) {
      case RESULT_ID_UNEXPOSED_TEXT ->
          StringManager.getString(locale, "result_message_unexposed_text");
      case RESULT_ID_TEXT_DETECTED_IN_IMAGE_VIEW ->
          StringManager.getString(locale, "result_message_text_detected_in_image_view");
      case RESULT_ID_MULTIPLE_UNEXPOSED_TEXTS ->
          StringManager.getString(locale, "result_message_multiple_unexposed_texts");
      default -> throw new IllegalStateException("Unsupported result id");
    };
  }

  @Override
  public String getShortMessageForResultData(
      Locale locale, int resultId, @Nullable ResultMetadata metadata) {
    String generated = generateMessageForResultId(locale, resultId);
    if (generated != null) {
      return generated;
    }

    return switch (resultId) {
      case RESULT_ID_UNEXPOSED_TEXT ->
          String.format(
              locale,
              StringManager.getString(locale, "result_message_brief_unexposed_text"),
              checkNotNull(metadata).getString(KEY_UNEXPOSED_TEXT));
      case RESULT_ID_TEXT_DETECTED_IN_IMAGE_VIEW ->
          String.format(
              locale,
              StringManager.getString(locale, "result_message_brief_text_detected_in_image_view"),
              checkNotNull(metadata).getString(KEY_TEXT_DETECTED_IN_IMAGE_VIEW));
      case RESULT_ID_MULTIPLE_UNEXPOSED_TEXTS ->
          String.format(
              locale,
              StringManager.getString(locale, "result_message_brief_multiple_unexposed_texts"),
              checkNotNull(metadata).getStringList(KEY_UNEXPOSED_TEXTS).get(0));
      default -> throw new IllegalStateException("Unsupported result id");
    };
  }

  /**
   * Runs this check on the given hierarchy.
   *
   * @param hierarchy The accessibility hierarchy to check.
   * @param fromRoot The root element from which to start the check, or {@code null} to check the
   *     entire hierarchy.
   * @param parameters Optional parameters for the check, such as OCR results.
   * @return A list of check results.
   */
  @Override
  public List<AccessibilityHierarchyCheckResult> runCheckOnHierarchy(
      AccessibilityHierarchy hierarchy,
      @Nullable ViewHierarchyElement fromRoot,
      @Nullable Parameters parameters) {
    HierarchyCheckResultCollection results = new HierarchyCheckResultCollection(this.getClass());
    OcrResult ocrResult = parameters == null ? null : parameters.getOcrResult();
    if (ocrResult == null) {
      results.addNotRun(RESULT_ID_OCR_RESULT_NOT_AVAILABLE);
      return results.getResults();
    }
    if (!includeNotImportantViews(hierarchy)) {
      results.addNotRun(RESULT_ID_RUN_ON_COMPRESSED_HIERARCHY);
      return results.getResults();
    }
    Map<ViewHierarchyElement, List<TextComponent>> elementToTextListMap =
        preprocessOcrResults(hierarchy, fromRoot, ocrResult);
    List<? extends ViewHierarchyElement> viewsToEval = getElementsToEvaluate(fromRoot, hierarchy);
    Locale locale = hierarchy.getDeviceState().getLocale();
    boolean containsCharacterLocations = anyViewHasTextCharacterLocations(viewsToEval);
    for (ViewHierarchyElement view : viewsToEval) {
      checkElement(
          view,
          results,
          elementToTextListMap.get(view),
          locale,
          viewsToEval,
          containsCharacterLocations);
    }
    return results.getResults();
  }

  /**
   * Checks if at least one view in {@code views} has a non-empty text character locations array.
   *
   * @param views The list of views to check.
   * @return {@code true} if at least one view has text character locations, {@code false}
   *     otherwise.
   */
  private boolean anyViewHasTextCharacterLocations(List<? extends ViewHierarchyElement> views) {
    for (ViewHierarchyElement view : views) {
      if (!view.getTextCharacterLocations().isEmpty()) {
        return true;
      }
    }
    return false;
  }

  /**
   * Preprocesses the OCR results and builds a mapping from {@link ViewHierarchyElement}s to their
   * best matching OCR results.
   *
   * @param hierarchy The accessibility hierarchy to check.
   * @param fromRoot The root element from which to start the check, or {@code null} to check the
   *     entire hierarchy.
   * @param ocrResult The OCR results to preprocess.
   * @return A map from view hierarchy elements to lists of matching text components.
   */
  private static Map<ViewHierarchyElement, List<TextComponent>> preprocessOcrResults(
      AccessibilityHierarchy hierarchy,
      @Nullable ViewHierarchyElement fromRoot,
      OcrResult ocrResult) {

    Map<ViewHierarchyElement, List<TextComponent>> elementToTextListMap = new HashMap<>();
    List<Rect> systemWindowBounds = getSystemWindowBounds(hierarchy);
    Rect activeWindowBounds = hierarchy.getActiveWindow().getBoundsInScreen();
    List<? extends ViewHierarchyElement> allViews = hierarchy.getActiveWindow().getAllViews();
    for (TextComponent textComponent : ocrResult.getTexts()) {
      if (!activeWindowBounds.contains(textComponent.getBoundsInScreen())) {
        // Ignore texts recognized outside the active window. The active window could be a modal
        // dialog and the bounds of a modal dialog could be only small part of the whole screen.
        continue;
      }

      if (isTextInsideSystemWindows(textComponent, systemWindowBounds)) {
        // Ignore texts recognized inside the system status bar, the navigation bar or the
        // soft keyboard
        continue;
      }

      if ((fromRoot != null)
          && !Rect.intersects(textComponent.getBoundsInScreen(), fromRoot.getBoundsInScreen())) {
        // Ignore texts recognized outside of the bounds of the root view if the given root view
        // is not null.
        continue;
      }

      Map<TextComponent, ViewHierarchyElement> map = buildBestMatchMap(textComponent, allViews);
      for (Map.Entry<TextComponent, ViewHierarchyElement> entry : map.entrySet()) {
        TextComponent text = entry.getKey();
        ViewHierarchyElement bestMatchElement = entry.getValue();
        List<TextComponent> textComponentList = elementToTextListMap.get(bestMatchElement);
        if (textComponentList == null) {
          textComponentList = new ArrayList<>();
          elementToTextListMap.put(bestMatchElement, textComponentList);
        }
        textComponentList.add(text);
      }
    }
    return elementToTextListMap;
  }

  /**
   * Checks a single view for unexposed text. Adds results to the given {@code results} collection.
   *
   * @param view The view to check.
   * @param results The collection of results to be updated.
   * @param textList The list of OCR text components associated with this view, or {@code null}.
   * @param locale The locale of the device at the time the hierarchy was captured.
   * @param viewsToEval All views being evaluated in the hierarchy.
   * @param containsCharacterLocations If {@code true}, indicates that at least one view in {@code
   *     viewsToEval} has text character locations.
   */
  private void checkElement(
      ViewHierarchyElement view,
      HierarchyCheckResultCollection results,
      @Nullable List<TextComponent> textList,
      Locale locale,
      List<? extends ViewHierarchyElement> viewsToEval,
      boolean containsCharacterLocations) {
    if (!Objects.equals(view.isVisibleToUser(), true)) {
      results.addNotRun(view, RESULT_ID_NOT_VISIBLE);
      return;
    }

    boolean isTextListEmpty = (textList == null) || textList.isEmpty();
    if (!isTextListEmpty && view.checkInstanceOf(IMAGE_VIEW_CLASS_NAME)) {
      // Any random texts could be possibly recognized in an image
      for (TextComponent text : checkNotNull(textList)) {
        addNotRunCheckResultForTextInImageView(view, text.getValue(), results);
      }
      return;
    }

    if (!view.isImportantForAccessibility()) {
      results.addNotRun(view, RESULT_ID_NOT_IMPORTANT_FOR_ACCESSIBILITY);
      return;
    }

    if (view.checkInstanceOf(ViewHierarchyElementUtils.WEB_VIEW_CLASS_NAME)
        && view.getChildViewCount() == 0) {
      results.addNotRun(view, RESULT_ID_WEB_CONTENT);
      return;
    }

    if (!ViewHierarchyElementUtils.shouldFocusView(view)) {
      results.addNotRun(view, RESULT_ID_SHOULD_NOT_FOCUS);
      return;
    }

    if (isTextListEmpty) {
      results.addNotRun(view, RESULT_ID_NO_MATCHING_OCR_TEXT);
      return;
    }

    for (AccessibilityHierarchyCheckResult result :
        mergeCheckResultsForOneViewIfPossible(
            checkTextComponents(
                view, checkNotNull(textList), locale, viewsToEval, containsCharacterLocations),
            view)) {
      results.add(result);
    }
  }

  private List<AccessibilityHierarchyCheckResult> checkTextComponents(
      ViewHierarchyElement view,
      List<TextComponent> textList,
      Locale locale,
      List<? extends ViewHierarchyElement> viewsToEval,
      boolean containsCharacterLocations) {
    HierarchyCheckResultCollection results = new HierarchyCheckResultCollection(this.getClass());
    for (TextComponent text : checkNotNull(textList)) {
      String ocrText = text.getValue();

      // If any view contains character locations, attempt to match the OCR text to known text
      // character locations. Even if this view doesn't contain them, views in its speakable subtree
      // might.
      List<ViewHierarchyElement> bestMatchTextViews =
          containsCharacterLocations
              ? filterViewsByOverlappingCharacterLocations(text, viewsToEval)
              : ImmutableList.of();
      if (bestMatchTextViews.size() == 1) {
        ViewHierarchyElement bestMatchView = bestMatchTextViews.get(0);
        String renderedText = matchTextToCharacterLocations(text, bestMatchView);
        if (ocrResultMatchesRenderedText(text.getValue(), renderedText)) {
          // Sometimes the OCR recognizes text incorrectly. If text character locations can be
          // derived from the accessibility hierarchy, the character bounds can be matched with
          // the OCR bounds to determine the actual text. If the OCR text is close enough, it
          // probably was an OCR error, and the rendered text is the actual speakable text.
          // If not, it's probably a more drastic mistake, and it's better to ignore this OCR
          // text entirely.
          ocrText = renderedText;
        } else {
          // If the OCR text bounds matches on screen character locations, but the OCR text itself
          // is too dissimilar from those characters, the OCR is likely wrong. Processing this
          // text component would likely cause a false positive, because the incorrect text cannot
          // exist in the accessibility hierarchy.
          continue;
        }
      } else if (bestMatchTextViews.size() > 1) {
        results.addNotRun(view, RESULT_ID_MULTIPLE_BEST_MATCH_VIEWS);
        continue;
      } else if (bestMatchTextViews.isEmpty() && (ocrText.length() == 1)) {
        // If character locations exist but there is no view that could contain text corresponding
        // to the OCR text, and the OCR text is a single character, the OCR is probably an icon.
        addNotRunCheckResultForSingleCharOcr(view, ocrText, results);
        continue;
      }

      SpannableString speakableText =
          ViewHierarchyElementUtils.getSpeakableTextForElement(view, locale);
      if (isTextMatching(ocrText, speakableText.toString())) {
        continue;
      }

      ViewHierarchyElement bestMatchViewIncludeNotImportantViews =
          findBestMatchView(
              text, view.getSelfAndAllDescendants(), /* includeNotImportantViews= */ true);
      if ((bestMatchViewIncludeNotImportantViews != null)
          && bestMatchViewIncludeNotImportantViews.checkInstanceOf(IMAGE_VIEW_CLASS_NAME)) {
        addNotRunCheckResultForTextInImageView(
            bestMatchViewIncludeNotImportantViews, text.getValue(), results);
        continue;
      }

      if (view.checkInstanceOf(SURFACE_VIEW_CLASS_NAME)) {
        // Returns one warning result for this SurfaceView because its texts may not be exposed to
        // accessibility services.
        results.addWarning(view, RESULT_ID_UNEXPOSED_TEXT_IN_SURFACE_VIEW);
        return results.getResults();
      }

      if (!view.getBoundsInScreen().contains(text.getBoundsInScreen())) {
        // Ignores the OCR text if it is barely inside the best match view, because this OCR text
        // may be outside of the active window. Processing this OCR text would likely to cause a
        // false positive.
        Rect intersection = view.getBoundsInScreen().intersect(text.getBoundsInScreen());
        if (intersection.area() < MIN_OCR_INTERSECTION_RATIO * text.getBoundsInScreen().area()) {
          continue;
        }
      }

      ResultMetadata resultMetadata = new HashMapResultMetadata();
      resultMetadata.putString(KEY_UNEXPOSED_TEXT, ocrText);
      resultMetadata.putString(KEY_OCR_BOUNDS, text.getBoundsInScreen().flattenToString());

      // Only reports a warning when the OCR result matches the text being rendered at the same
      // position.
      if (bestMatchTextViews.isEmpty()) {
        results.addInfo(view, RESULT_ID_UNEXPOSED_TEXT, resultMetadata);
      } else {
        results.addWarning(view, RESULT_ID_UNEXPOSED_TEXT, resultMetadata);
      }
    }
    return results.getResults();
  }

  @Nullable
  private static String generateMessageForResultId(Locale locale, int resultId) {
    String messageId = MESSAGE_IDS.get(resultId);
    return (messageId == null) ? null : StringManager.getString(locale, messageId);
  }

  private ImmutableList<AccessibilityHierarchyCheckResult> mergeCheckResultsForOneViewIfPossible(
      List<AccessibilityHierarchyCheckResult> results, ViewHierarchyElement view) {
    List<AccessibilityHierarchyCheckResult> unexposedTextWarnings = new ArrayList<>();
    List<AccessibilityHierarchyCheckResult> unexposedTextInfos = new ArrayList<>();
    List<AccessibilityHierarchyCheckResult> otherResults = new ArrayList<>();
    for (AccessibilityHierarchyCheckResult result : results) {
      if (result.getResultId() == RESULT_ID_UNEXPOSED_TEXT) {
        if (result.getType() == AccessibilityCheckResultType.WARNING) {
          unexposedTextWarnings.add(result);
        } else if (result.getType() == AccessibilityCheckResultType.INFO) {
          unexposedTextInfos.add(result);
        }
      } else {
        otherResults.add(result);
      }
    }

    ImmutableList.Builder<AccessibilityHierarchyCheckResult> builder = ImmutableList.builder();
    return builder
        .addAll(
            mergeUnexposedTextCheckResults(
                unexposedTextWarnings, AccessibilityCheckResultType.WARNING, view))
        .addAll(
            mergeUnexposedTextCheckResults(
                unexposedTextInfos, AccessibilityCheckResultType.INFO, view))
        .addAll(otherResults)
        .build();
  }

  private List<AccessibilityHierarchyCheckResult> mergeUnexposedTextCheckResults(
      List<AccessibilityHierarchyCheckResult> results,
      AccessibilityCheckResultType resultType,
      ViewHierarchyElement view) {

    if (results.size() > MERGE_MULTIPLE_UNEXPOSED_OCR_RESULTS_IN_ONE_VIEW_THRESHOLD) {
      ResultMetadata resultMetadata = new HashMapResultMetadata();
      List<String> unexposedTexts = new ArrayList<>();
      for (AccessibilityHierarchyCheckResult result : results) {
        ResultMetadata metadata = checkNotNull(result.getMetadata());
        unexposedTexts.add(checkNotNull(metadata.getString(KEY_UNEXPOSED_TEXT)));
      }

      resultMetadata.putStringList(KEY_UNEXPOSED_TEXTS, unexposedTexts);
      return ImmutableList.of(
          new AccessibilityHierarchyCheckResult(
              this.getClass(),
              resultType,
              view,
              RESULT_ID_MULTIPLE_UNEXPOSED_TEXTS,
              resultMetadata));
    } else {
      return results;
    }
  }

  private void addNotRunCheckResultForTextInImageView(
      ViewHierarchyElement view, String text, HierarchyCheckResultCollection results) {
    ResultMetadata resultMetadata = new HashMapResultMetadata();
    resultMetadata.putString(KEY_TEXT_DETECTED_IN_IMAGE_VIEW, text);
    results.addNotRun(view, RESULT_ID_TEXT_DETECTED_IN_IMAGE_VIEW, resultMetadata);
  }

  private void addNotRunCheckResultForSingleCharOcr(
      ViewHierarchyElement view, String ocrText, HierarchyCheckResultCollection results) {
    // If only a single character is recognized and it doesn't correspond to any text
    // character locations, it's probably an icon, such as a close icon. This is not text
    // and should be ignored.
    ResultMetadata resultMetadata = new HashMapResultMetadata();
    resultMetadata.putString(KEY_UNEXPOSED_TEXT, ocrText);
    results.addNotRun(view, RESULT_ID_SINGLE_OCR_CHARACTER_WITHOUT_TEXT, resultMetadata);
  }

  /**
   * Returns a list of the bounds of the system windows (status bar, navigation bar and soft
   * keyboard) in screen coordinates.
   *
   * <p>The returned list contains the bounds of the soft keyboard only if the soft keyboard is
   * shown.
   *
   * @param hierarchy The accessibility hierarchy to check.
   * @return A list of rectangles representing system window bounds.
   */
  private static List<Rect> getSystemWindowBounds(AccessibilityHierarchy hierarchy) {
    List<Rect> systemWindowBounds = new ArrayList<>();
    Collection<? extends WindowHierarchyElement> windows = hierarchy.getAllWindows();
    for (WindowHierarchyElement window : windows) {
      Integer windowType = window.getType();
      if ((windowType != null)
          && ((windowType == WindowHierarchyElement.WINDOW_TYPE_SYSTEM)
              || (windowType == WindowHierarchyElement.WINDOW_TYPE_INPUT_METHOD))) {
        systemWindowBounds.add(window.getBoundsInScreen());
      }
    }
    return systemWindowBounds;
  }

  private static boolean isTextInsideSystemWindows(
      TextComponent textComponent, List<Rect> systemWindowBounds) {
    for (Rect windowBoundsInScreen : systemWindowBounds) {
      if (windowBoundsInScreen.contains(textComponent.getBoundsInScreen())) {
        return true;
      }
    }
    return false;
  }

  private static boolean ocrResultMatchesRenderedText(String ocrText, String renderedText) {
    return editDistance(ocrText, renderedText) <= OCR_EDIT_DISTANCE_THRESHOLD;
  }

  /**
   * Checks whether the recognized text matches the given target text.
   *
   * @param text The OCR recognized text.
   * @param targetText The speakable text of a view.
   * @return {@code true} if the OCR text is considered a match for the target text.
   */
  private static boolean isTextMatching(String text, String targetText) {
    if (TextUtils.isEmpty(targetText)) {
      return false;
    }

    if (targetText.contains(text)) {
      return true;
    }

    // Keep only Latin letters and numbers (alphanumeric)

    String asciiOcrText = Ascii.toLowerCase(text.replaceAll("[^a-zA-Z0-9]", ""));
    String asciiSpeakableText = Ascii.toLowerCase(targetText.replaceAll("[^a-zA-Z0-9]", ""));
    if (asciiSpeakableText.contains(asciiOcrText)) {
      return true;
    }

    // OCR engine always makes recognition errors. If the edit distance between the two strings is
    // less than 1, the recognized text is accepted as a match of the speakable text.
    if ((abs(asciiOcrText.length() - asciiSpeakableText.length()) <= 1)
        && editDistance(asciiOcrText, asciiSpeakableText) <= 1) {
      return true;
    }

    // Allows a 1-character difference at the beginning or end of the recognized text and a
    // substring of the spoken text, because the recognized text may contain one more character
    // recognized from an adjacent icon.

    if (asciiOcrText.length() >= MIN_OCR_TEXT_LENGTH_TO_CHECK_SUBSTRING_OF_SPEAKABLE_TEXT_THRESHOLD
        && (asciiSpeakableText.contains(asciiOcrText.substring(1))
            || asciiSpeakableText.contains(asciiOcrText.substring(0, asciiOcrText.length() - 1)))) {
      return true;
    }

    return false;
  }

  /**
   * Flattens the given {@link TextComponent} to a list of smaller {@link TextComponent}.
   *
   * @param textComponent The text component to flatten.
   * @return A list of text components, each representing one word and having an empty child list.
   */
  private static List<TextComponent> flattenTextComponent(TextComponent textComponent) {
    List<TextComponent> components = new ArrayList<>();
    if (textComponent.getComponents().isEmpty()) {
      if ((textComponent.getConfidence() == null)
          || (checkNotNull(textComponent.getConfidence()) > CONFIDENCE_FILTER_THRESHOLD)) {
        components.add(textComponent);
      }
    } else {
      for (TextComponent subText : textComponent.getComponents()) {
        components.addAll(flattenTextComponent(subText));
      }
    }
    return components;
  }

  /**
   * Creates a mapping from OCR texts to their best match views that are important for
   * accessibility.
   *
   * <p>The best match views must be important for accessibility because each OCR text will be
   * compared with the speakable text of its best match view to determine whether the OCR text has
   * been exposed to the accessibility service.
   *
   * <p>NOTE: TextComponent values in the result's keys may not appear within the textComponent
   * input parameter. Each value will either be an individual word (leaf) from the input, or a group
   * of consecutive words. In either case, getComponents() will return an empty list.
   *
   * <p>Group consecutive texts together when
   *
   * <ul>
   *   <li>They are in the same line meaning that the ranges of their vertical coordinates intersect
   *   <li>They have the same best match view in all views including views that are not important
   *       for accessibility
   *   <li>They have the same best match view in all views that are important for accessibility
   * </ul>
   *
   * <p>NOTE: This algorithm assumes that the text is written horizontally.
   *
   * @param textComponent The text component to process.
   * @param allViews The list of all views in the active window.
   * @return A map from text components to their best matching view.
   */
  @SuppressWarnings("ReferenceEquality")
  private static Map<TextComponent, ViewHierarchyElement> buildBestMatchMap(
      TextComponent textComponent, List<? extends ViewHierarchyElement> allViews) {
    Map<TextComponent, ViewHierarchyElement> map = new HashMap<>();

    List<TextComponent> wordList = flattenTextComponent(textComponent);
    Map<TextComponent, Integer> wordStartIndexMap = createWordStartIndices(wordList, textComponent);

    // Regroup text segments in the TextComponent as they may have different best match views.
    List<TextComponent> consecutiveWordList = new ArrayList<>();
    ViewHierarchyElement lastBestMatchA11yImportantOnly = null;
    ViewHierarchyElement lastBestMatchIncludingA11yNotImportant = null;
    TextComponent lastSubText = null;

    for (TextComponent word : wordList) {
      ViewHierarchyElement bestMatchViewA11yImportantOnly =
          findBestMatchView(word, allViews, /* includeNotImportantViews= */ false);
      ViewHierarchyElement bestMatchViewIncludingA11yNotImportant =
          findBestMatchView(word, allViews, /* includeNotImportantViews= */ true);
      if ((bestMatchViewA11yImportantOnly == null)
          || (bestMatchViewIncludingA11yNotImportant == null)) {
        continue;
      }

      if ((lastBestMatchA11yImportantOnly == null)
          || (isSameLine(word, checkNotNull(lastSubText))
              && ((bestMatchViewIncludingA11yNotImportant == lastBestMatchIncludingA11yNotImportant)
                  && (bestMatchViewA11yImportantOnly == lastBestMatchA11yImportantOnly)))) {
        consecutiveWordList.add(word);
      } else {
        String substring =
            getSubString(textComponent.getValue(), consecutiveWordList, wordStartIndexMap);
        map.put(
            TextComponent.newBuilder(substring, getSubStringBoundsInScreen(consecutiveWordList))
                .build(),
            lastBestMatchA11yImportantOnly);

        consecutiveWordList = new ArrayList<>();
        consecutiveWordList.add(word);
      }
      lastSubText = word;
      lastBestMatchA11yImportantOnly = bestMatchViewA11yImportantOnly;
      lastBestMatchIncludingA11yNotImportant = bestMatchViewIncludingA11yNotImportant;
    }

    if ((lastBestMatchA11yImportantOnly != null) && !consecutiveWordList.isEmpty()) {
      String substring =
          getSubString(textComponent.getValue(), consecutiveWordList, wordStartIndexMap);
      map.put(
          TextComponent.newBuilder(substring, getSubStringBoundsInScreen(consecutiveWordList))
              .build(),
          lastBestMatchA11yImportantOnly);
    }

    return map;
  }

  /**
   * Creates a mapping from each word in a paragraph to the index of the word's first character in
   * the paragraph.
   *
   * @param wordList The list of words in the paragraph.
   * @param paragraph The text component representing the paragraph.
   * @return A map from text components (words) to their start index in the paragraph.
   */
  private static Map<TextComponent, Integer> createWordStartIndices(
      List<TextComponent> wordList, TextComponent paragraph) {
    Map<TextComponent, Integer> wordStartIndexMap = new HashMap<>();
    int startIndex = 0;
    for (TextComponent subText : wordList) {
      startIndex = paragraph.getValue().indexOf(subText.getValue(), startIndex);
      wordStartIndexMap.put(subText, startIndex);
      startIndex += subText.getValue().length();
    }
    return wordStartIndexMap;
  }

  /**
   * Returns {@code true} if the ranges of the vertical coordinates of two text components
   * intersect.
   */
  private static boolean isSameLine(TextComponent firstWord, TextComponent secondWord) {
    return (secondWord.getBoundsInScreen().getTop() < firstWord.getBoundsInScreen().getBottom())
        && (firstWord.getBoundsInScreen().getTop() < secondWord.getBoundsInScreen().getBottom());
  }

  /**
   * Returns a sub string of the given paragraph that contains a list of consecutive words.
   *
   * <p>For example, "this is an example" is a paragraph and its sub string "is an example" will be
   * returned for a consecutive list of words ("is", "an, "example").
   *
   * @param paragraph A paragraph that may be composed of multiple lines of text
   * @param consecutiveWordList The consecutive words in the paragraph
   * @param wordStartIndexMap A mapping from a word to the index of the word's first character in
   *     the paragraph
   * @return The substring of the paragraph corresponding to the consecutive words.
   */
  private static String getSubString(
      String paragraph,
      List<TextComponent> consecutiveWordList,
      Map<TextComponent, Integer> wordStartIndexMap) {
    if (consecutiveWordList.size() == 1) {
      return consecutiveWordList.get(0).getValue();
    }

    TextComponent lastTextComponent = Iterables.getLast(consecutiveWordList);
    return paragraph.substring(
        checkNotNull(wordStartIndexMap.get(consecutiveWordList.get(0))),
        checkNotNull(wordStartIndexMap.get(lastTextComponent))
            + lastTextComponent.getValue().length());
  }

  /**
   * Calculates the smallest rectangle that covers the screen bounds of all the text components in
   * the given {@link TextComponent} list.
   *
   * @param wordList The list of text components.
   * @return The bounding box of all text components.
   */
  private static Rect getSubStringBoundsInScreen(List<TextComponent> wordList) {
    if (wordList.isEmpty()) {
      return Rect.EMPTY;
    }
    Rect subRect = wordList.get(0).getBoundsInScreen();
    for (int i = 1; i < wordList.size(); i++) {
      subRect = subRect.union(wordList.get(i).getBoundsInScreen());
    }
    return subRect;
  }

  /**
   * If includeNotImportantViews is true, returns the view (among allViews) that has the best match
   * between its visible region and that of the text; that is, the highest intersection over union.
   * If includeNotImportantViews is false, returns the view that has the best match from among only
   * those views that are important for accessibility and focusable.
   *
   * @param textComponent The text component to match.
   * @param allViews The list of views to search within.
   * @param includeNotImportantViews If {@code true}, include views that are not important for
   *     accessibility in the search.
   * @return The best matching view, or {@code null} if the region of the text does not intersect
   *     with any qualified view.
   */
  @Nullable
  private static ViewHierarchyElement findBestMatchView(
      TextComponent textComponent,
      List<? extends ViewHierarchyElement> allViews,
      boolean includeNotImportantViews) {
    // If there are elements with text that overlap with textComponent, it is highly likely one of
    // those is the best match view, regardless of exact IOU scores. If so, only iterate through the
    // overlapping views. If no views have text overlapping textComponent, iterate over all views.
    //
    // There are multiple cases to consider involving includeNotImportantViews and the number of
    // overlapping views with text character locations.
    //
    // includeNotImportantViews == true:
    //   0 overlapping views: no views found, search allViews.
    //   1 or more overlapping views: views found, search only overlapping views.
    // includeNotImportantViews == false:
    //   0 overlapping views: no views found, search allViews.
    //   1 overlapping view: view found, but that view might not be important for accessibility.
    //       Search only that view's nearest focusable for accessibility ancestor.
    //   2 or more overlapping views: views found, but they might not be important for
    //       accessibility. It would be ambiguous to traverse the tree for all those views'
    //       ancestors. Instead, search all views.
    List<? extends ViewHierarchyElement> viewsWithOverlappingCharacters =
        filterViewsByOverlappingCharacterLocations(textComponent, allViews);
    if (includeNotImportantViews && !viewsWithOverlappingCharacters.isEmpty()) {
      allViews = viewsWithOverlappingCharacters;
    } else if (!includeNotImportantViews && viewsWithOverlappingCharacters.size() == 1) {
      ViewHierarchyElement focusableForAccessibilityAncestor =
          ViewHierarchyElementUtils.getFocusableForAccessibilityAncestor(
              viewsWithOverlappingCharacters.get(0));
      if (focusableForAccessibilityAncestor != null) {
        // If there's only one view, no need to calculate IOU scores.
        return focusableForAccessibilityAncestor;
      }
    }

    ViewHierarchyElement bestMatch = null;
    float highestIou = 0;
    for (ViewHierarchyElement view : allViews) {
      if (!includeNotImportantViews) {
        if (!view.isImportantForAccessibility() || !shouldFocusView(view)) {
          continue;
        }
      }

      float iou =
          calculateIntersectionOverUnion(
              view.getBoundsInScreen(), textComponent.getBoundsInScreen());
      if (iou > 0 && iou >= highestIou) {
        bestMatch = view;
        highestIou = iou;
      }
    }

    return bestMatch;
  }

  /**
   * Returns the views in {@code allViews} whose text character locations intersect with the bounds
   * of {@code textComponent}.
   *
   * <p>Views without text character locations are not returned.
   *
   * @param textComponent The text component to check for overlap.
   * @param allViews The list of views to filter.
   * @return A list of views with overlapping character locations.
   */
  private static List<ViewHierarchyElement> filterViewsByOverlappingCharacterLocations(
      TextComponent textComponent, List<? extends ViewHierarchyElement> allViews) {
    List<ViewHierarchyElement> results = new ArrayList<>();
    for (ViewHierarchyElement view : allViews) {
      for (Rect charBounds : view.getTextCharacterLocations()) {
        if (Rect.intersects(textComponent.getBoundsInScreen(), charBounds)) {
          results.add(view);
          break;
        }
      }
    }
    return results;
  }

  /**
   * Calculates a string from the text character locations in {@code view} that match the bounds of
   * {@code ocrText}.
   *
   * @param ocrText A TextComponent representing on screen text.
   * @param view The view whose text components should be used to construct the returned string.
   * @return A string containing characters in {@code view} that match the bounds of {@code
   *     ocrText}.
   */
  private static String matchTextToCharacterLocations(
      TextComponent ocrText, ViewHierarchyElement view) {
    SpannableString viewText = checkNotNull(view.getText());
    StringBuilder stringBuilder = new StringBuilder();
    int cp;
    for (int i = 0, ci = 0;
        i < view.getTextCharacterLocations().size() && ci < viewText.length();
        i++, ci += Character.charCount(cp)) {
      cp = Character.codePointAt(viewText, ci);
      if (Rect.intersects(view.getTextCharacterLocations().get(i), ocrText.getBoundsInScreen())) {
        stringBuilder.appendCodePoint(cp);
      }
    }
    return stringBuilder.toString();
  }

  private static float calculateIntersectionOverUnion(Rect r1, Rect r2) {
    if (!Rect.intersects(r1, r2)) {
      return 0;
    }

    Rect union = r1.union(r2);
    Rect intersect = r1.intersect(r2);
    return (float) intersect.area() / (float) union.area();
  }

  /**
   * Returns the Levenshtein edit distance between the two given strings.
   *
   * <p>Assumes that both strings are lowercase.
   */
  private static int editDistance(String s1, String s2) {
    // Make sure s2 is shorter than s1
    if (s1.length() < s2.length()) {
      String temp = s2;
      s2 = s1;
      s1 = temp;
    }

    int[] costs = new int[s2.length() + 1];
    for (int i = 0; i <= s1.length(); i++) {
      int lastValue = i;
      for (int j = 0; j <= s2.length(); j++) {
        if (i == 0) {
          costs[j] = j;
        } else {
          if (j > 0) {
            int newValue = costs[j - 1];
            if (s1.charAt(i - 1) != s2.charAt(j - 1)) {
              newValue = min(newValue, lastValue, costs[j]) + 1;
            }
            costs[j - 1] = lastValue;
            lastValue = newValue;
          }
        }
      }
      if (i > 0) {
        costs[s2.length()] = lastValue;
      }
    }
    return costs[s2.length()];
  }

  /** Returns true if the hierarchy includes elements that are not important for accessibility. */
  private static boolean includeNotImportantViews(AccessibilityHierarchy hierarchy) {
    for (WindowHierarchyElement window : hierarchy.getAllWindows()) {
      for (ViewHierarchyElement view : window.getAllViews()) {
        if (!view.isImportantForAccessibility()) {
          return true;
        }
      }
    }
    return false;
  }
}
