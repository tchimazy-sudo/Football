package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Man in the Middle`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Man in the Middle", context.getString(R.string.app_name))
    }

    @Test
    fun `main activity launches cleanly`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertEquals("Man in the Middle", activity.getString(R.string.app_name))
        controller.pause().stop().destroy()
    }
}
