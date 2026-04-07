package com.google.android.apps.common.testing.accessibility.framework.checks;

import static com.google.common.base.Preconditions.checkNotNull;

import androidx.annotation.Nullable;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheck.Category;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityHierarchyCheck;
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityHierarchyCheckResult;
import com.google.android.apps.common.testing.accessibility.framework.HashMapResultMetadata;
import com.google.android.apps.common.testing.accessibility.framework.HierarchyCheckResultCollection;
import com.google.android.apps.common.testing.accessibility.framework.Parameters;
import com.google.android.apps.common.testing.accessibility.framework.ResultMetadata;
import com.google.android.apps.common.testing.accessibility.framework.replacements.SpannableString;
import com.google.android.apps.common.testing.accessibility.framework.replacements.TextUtils;
import com.google.android.apps.common.testing.accessibility.framework.strings.StringManager;
import com.google.android.apps.common.testing.accessibility.framework.uielement.AccessibilityHierarchy;
import com.google.android.apps.common.testing.accessibility.framework.uielement.ViewHierarchyElement;
import com.google.common.collect.ImmutableMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Check that if a control has an accessibility label, then it matches the text displayed visibly.
 * If it does not match, then see if the accessibility label starts with the visible text.
 *
 * <p>This is similar to {@link UnexposedTextCheck} but does not require OCR.
 */
public class MatchingTextCheck extends AccessibilityHierarchyCheck {

  /** Result when the element is not visible. */
  public static final int RESULT_ID_NOT_VISIBLE = 1;

  /** Result when the element is not a control. */
  public static final int RESULT_ID_NOT_A_CONTROL = 2;

  /** Result when the element has no text. */
  public static final int RESULT_ID_NO_TEXT = 3;

  /** Result when the element has no content description. */
  public static final int RESULT_ID_NO_CONTENT_DESCRIPTION = 4;

  /** Result when the content description does not contain the visible text. */
  public static final int RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_CONTAIN_VISIBLE_TEXT = 5;

  /** Result when the content description does not start with the visible text. */
  public static final int RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_START_WITH_VISIBLE_TEXT = 6;

  /**
   * Result metadata key for an element's visible text as a {@code String}. Populated in results
   * with {@link #RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_START_WITH_VISIBLE_TEXT} or {@link
   * #RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_CONTAIN_VISIBLE_TEXT}.
   */
  public static final String KEY_VISIBLE_TEXT = "KEY_VISIBLE_TEXT";

  /**
   * Result metadata key for an element's content description as a {@code String}. Populated in
   * results with {@link #RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_START_WITH_VISIBLE_TEXT} or {@link
   * #RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_CONTAIN_VISIBLE_TEXT}.
   */
  public static final String KEY_CONTENT_DESCRIPTION = "KEY_CONTENT_DESCRIPTION";

  /** Map of result IDs to the IDs of messages without placeholders. */
  private static final ImmutableMap<Integer, String> MESSAGE_IDS =
      ImmutableMap.of(
          RESULT_ID_NOT_VISIBLE, "result_message_not_visible",
          RESULT_ID_NOT_A_CONTROL, "result_message_not_a_control",
          RESULT_ID_NO_TEXT, "result_message_no_text",
          RESULT_ID_NO_CONTENT_DESCRIPTION, "result_message_no_content_desc");

  @Override
  @Nullable
  protected String getHelpTopic() {
    // TODO: b/469080565 - Create help article and then remove getHelpUrl().
    return null;
  }

  @Override
  @Nullable
  public String getHelpUrl() {
    return "http://go/atf-description-matches-visible-text-check";
  }

  @Override
  public Category getCategory() {
    return Category.CONTENT_LABELING;
  }

  @Override
  public String getTitleMessage(Locale locale) {
    return StringManager.getString(locale, "check_title_matching_text");
  }

  @Override
  public List<AccessibilityHierarchyCheckResult> runCheckOnHierarchy(
      AccessibilityHierarchy hierarchy,
      @Nullable ViewHierarchyElement fromRoot,
      @Nullable Parameters parameters) {
    HierarchyCheckResultCollection results = new HierarchyCheckResultCollection(this.getClass());
    for (ViewHierarchyElement element : getElementsToEvaluate(fromRoot, hierarchy)) {
      checkElement(element, results);
    }
    return results.getResults();
  }

  private static void checkElement(
      ViewHierarchyElement element, HierarchyCheckResultCollection results) {
    Integer reasonNotRun = whyNotRun(element);
    if (reasonNotRun != null) {
      results.addNotRun(element, reasonNotRun);
      return;
    }

    SpannableString text = element.getText();
    if (TextUtils.isEmpty(text)) {
      results.addNotRun(element, RESULT_ID_NO_TEXT);
      return;
    }
    SpannableString contentDescription = element.getContentDescription();
    if (TextUtils.isEmpty(contentDescription)) {
      results.addNotRun(element, RESULT_ID_NO_CONTENT_DESCRIPTION);
      return;
    }

    if (startsWithIgnoreCase(contentDescription, text)) {
      return; // Satisfies criteria
    }

    String contentDescriptionString = contentDescription.toString();
    String textString = text.toString();
    ResultMetadata metadata = new HashMapResultMetadata();
    metadata.putString(KEY_VISIBLE_TEXT, textString);
    metadata.putString(KEY_CONTENT_DESCRIPTION, contentDescriptionString);
    if (containsIgnoreCase(contentDescriptionString, textString)) {
      results.addWarning(
          element, RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_START_WITH_VISIBLE_TEXT, metadata);
    } else {
      results.addError(
          element, RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_CONTAIN_VISIBLE_TEXT, metadata);
    }
  }

  /**
   * Returns true if the given {@code text} starts with the given {@code prefix} ignoring case.
   *
   * <p>This method does not create new String objects and works correctly for Unicode characters.
   * However, it does not handle normalization of the text so it not linguistically precise for all
   * languages (e.g. Turkish or German).
   */
  private static boolean startsWithIgnoreCase(CharSequence text, CharSequence prefix) {
    final int prefixLen = prefix.length();

    // Text cannot start with prefix if prefix is longer
    if (prefixLen > text.length()) {
      return false;
    }

    for (int i = 0; i < prefixLen; i++) {
      char c1 = text.charAt(i);
      char c2 = prefix.charAt(i);

      // Exact match (Fastest path)
      if (c1 == c2) {
        continue;
      }

      // Try Uppercase (Handling most Unicode case foldings)
      char u1 = Character.toUpperCase(c1);
      char u2 = Character.toUpperCase(c2);
      if (u1 == u2) {
        continue;
      }

      // Try Lowercase of the Uppercase
      // This is necessary for Georgian and other edge cases where
      // toUpperCase does not resolve to the same char, but toLowerCase(toUpperCase) does.
      if (Character.toLowerCase(u1) == Character.toLowerCase(u2)) {
        continue;
      }

      // If all checks fail, they don't match
      return false;
    }
    return true;
  }

  /**
   * Returns true if the given {@code text} contains the given {@code str} ignoring case.
   *
   * <p>This method does not create new String objects and works correctly for Unicode characters.
   * However, it does not handle normalization of the text so it not linguistically precise for all
   * languages (e.g. Turkish or German).
   */
  private static boolean containsIgnoreCase(String text, String str) {
    final int strLength = str.length();

    // 'text' cannot start with 'str' if 'str' is longer
    if (text.length() < strLength) {
      return false;
    }

    // Iterate through 'src' and check for match at every position
    // We only need to iterate until there are enough characters left to hold 'text'
    final int limit = text.length() - strLength;
    for (int i = 0; i <= limit; i++) {
      if (text.regionMatches(/* ignoreCase= */ true, i, str, 0, strLength)) {
        return true;
      }
    }

    return false;
  }

  /**
   * Returns a result ID indicating why this check should not be evaluated for this element, or
   * {@code null}.
   */
  @Nullable
  private static Integer whyNotRun(ViewHierarchyElement element) {
    if (Objects.equals(element.isVisibleToUser(), false)) {
      return RESULT_ID_NOT_VISIBLE;
    }
    if (!(element.isClickable()
        || element.isLongClickable()
        || Objects.equals(element.isCheckable(), true))) {
      return RESULT_ID_NOT_A_CONTROL;
    }

    return null;
  }

  @Override
  public String getMessageForResultData(
      Locale locale, int resultId, @Nullable ResultMetadata metadata) {
    return generateMessageForResultId(locale, resultId, metadata);
  }

  @Override
  public String getShortMessageForResultData(
      Locale locale, int resultId, @Nullable ResultMetadata metadata) {
    return generateMessageForResultId(locale, resultId, metadata);
  }

  private static String generateMessageForResultId(
      Locale locale, int resultId, @Nullable ResultMetadata metadata) {
    String messageId = MESSAGE_IDS.get(resultId);
    if (messageId != null) {
      return StringManager.getString(locale, messageId);
    }

    return switch (resultId) {
      case RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_CONTAIN_VISIBLE_TEXT ->
          String.format(
              locale,
              StringManager.getString(
                  locale, "result_message_content_description_does_not_contain_visible_text"),
              checkNotNull(metadata).getString(KEY_CONTENT_DESCRIPTION),
              checkNotNull(metadata).getString(KEY_VISIBLE_TEXT));
      case RESULT_ID_CONTENT_DESCRIPTION_DOES_NOT_START_WITH_VISIBLE_TEXT ->
          String.format(
              locale,
              StringManager.getString(
                  locale, "result_message_content_description_does_not_start_with_visible_text"),
              checkNotNull(metadata).getString(KEY_CONTENT_DESCRIPTION),
              checkNotNull(metadata).getString(KEY_VISIBLE_TEXT));
      default -> throw new IllegalStateException("Unsupported result id");
    };
  }
}
