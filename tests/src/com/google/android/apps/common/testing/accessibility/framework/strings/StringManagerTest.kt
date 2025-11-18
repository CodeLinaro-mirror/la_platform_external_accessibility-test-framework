/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.google.android.apps.common.testing.accessibility.framework.strings

import com.google.common.truth.Truth.assertThat
import java.util.ListResourceBundle
import java.util.Locale
import java.util.MissingResourceException
import java.util.ResourceBundle
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/** Tests for [StringManager] */
@RunWith(AndroidJUnit4::class)
class StringManagerTest {

  private val testBundle: ResourceBundle =
      object : ListResourceBundle() {
        override fun getContents(): Array<Array<Any>> {
          return arrayOf(arrayOf("test_key", "test_value"))
        }
      }

  @After
  fun tearDown() {
    // Reset the provider to allow default behavior if other tests need it
    StringManager.setResourceBundleProvider(null)
  }

  @Test
  fun setResourceBundleProvider_getString_returnsStringFromProvidedBundle() {
    val provider = StringManager.ResourceBundleProvider { testBundle }
    StringManager.setResourceBundleProvider(provider)

    val result = StringManager.getString(Locale.US, "test_key")

    assertThat(result).isEqualTo("test_value")
  }

  @Test(expected = MissingResourceException::class)
  fun getString_keyNotFound_throwsException() {
    val provider = StringManager.ResourceBundleProvider { testBundle }
    StringManager.setResourceBundleProvider(provider)

    StringManager.getString(Locale.US, "non_existent_key")
  }

  @Test
  fun getString_nullProvider_usesDefaultBundle() {
    // This test relies on the default resource bundle being available to the test runner.
    // The string "clickable" is defined in the library's resources.
    StringManager.setResourceBundleProvider(null)
    val summary = StringManager.getString(Locale.US, "clickable")
    assertThat(summary).contains("clickable")
  }
}
