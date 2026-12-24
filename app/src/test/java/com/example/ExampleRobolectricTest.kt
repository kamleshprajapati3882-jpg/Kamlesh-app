package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.security.LearningAndDevEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `json formatter validates beautifies and minifies`() {
    val valid = LearningAndDevEngine.formatJson("{\"a\":1,\"b\":[2,3]}", minify = false)
    assertTrue(valid.isSuccess)
    assertTrue(valid.getOrThrow().contains("\n"))

    val minified = LearningAndDevEngine.formatJson("{ \"a\" : 1 }", minify = true)
    assertEquals("{\"a\":1}", minified.getOrNull())

    val invalid = LearningAndDevEngine.formatJson("{bad json")
    assertTrue(invalid.isFailure)
  }
}
