package io.github.gonbei774.calisthenicsmemory

import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.canStart
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CanStartTest {
    @Test fun `a program with no exercises cannot be started, anything else can`() {
        assertFalse(canStart(TodoTask.TYPE_PROGRAM, 1) { 0 })
        assertTrue(canStart(TodoTask.TYPE_PROGRAM, 1) { 3 })
        assertTrue(canStart(TodoTask.TYPE_EXERCISE, 1) { 0 })
    }
}
