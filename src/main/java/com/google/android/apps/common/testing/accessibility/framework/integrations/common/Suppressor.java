package com.google.android.apps.common.testing.accessibility.framework.integrations.common;

import static org.hamcrest.Matchers.anyOf;

import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import java.util.ArrayList;
import java.util.List;
import org.hamcrest.Matcher;

/**
 * Creates suppressing matchers that affect global and test specific results.
 *
 * <p>This is useful to suppress certain check results from throwing exceptions when they are false
 * positives or they are real issues to be addressed in the future.
 */
public class Suppressor<C extends AccessibilityCheckResult> {
  private final List<Matcher<? super C>> testSpecificSuppressingResultMatcherList =
      new ArrayList<>();

  private final List<Matcher<? super C>> suppressingResultMatcherList = new ArrayList<>();

  public void clearTestSpecificSuppressingResultMatcher() {
    testSpecificSuppressingResultMatcherList.clear();
  }

  /** Combines the test specific and global suppressing matcher list into one matcher. */
  public Matcher<? super C> getMatcher() {
    return anyOf(
        anyOf(testSpecificSuppressingResultMatcherList), anyOf(suppressingResultMatcherList));
  }

  /**
   * Adds a suppressing matcher entry that will only be retained until {@link
   * #clearTestSpecificSuppressingResultMatcher()} has been called, typically at the beginning of a
   * new test.
   */
  @CanIgnoreReturnValue
  public Suppressor<C> addTestSpecificSuppressingResultMatcher(Matcher<? super C> matcher) {
    testSpecificSuppressingResultMatcherList.add(matcher);
    return this;
  }

  /**
   * Adds a suppressing matcher entry that will be retained for the life of the Suppressor,
   * typically the life of the test class.
   */
  @CanIgnoreReturnValue
  public Suppressor<C> addSuppressingResultMatcher(Matcher<? super C> matcher) {
    suppressingResultMatcherList.add(matcher);
    return this;
  }
}
