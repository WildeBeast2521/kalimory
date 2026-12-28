package io.github.gonbei774.calisthenicsmemory.data

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import io.github.gonbei774.calisthenicsmemory.Screen
import io.github.gonbei774.calisthenicsmemory.forgetDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppDatabaseTest {
    @Before @After fun forget() = forgetDatabase()

    @Test fun `callers that ask at the same moment get one database`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val barrier = CyclicBarrier(8)
        val pool = Executors.newFixedThreadPool(8)
        val built = List(8) { pool.submit(Callable { barrier.await(); System.identityHashCode(AppDatabase.getDatabase(context)) }) }.map { it.get() }
        pool.shutdown()
        assertEquals(1, built.toSet().size)
    }

    @Test fun `a screen's saved state has the same key in every process`() {
        // A plain object would print a hash that changes with the process.
        assertEquals("Create", Screen.Create.toString())
    }
}
