package io.github.gonbei774.calisthenicsmemory.ui.design

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/** One stepper control: the shared pill, and only its few typed forms around it. */
class OneStepperTest {
    @Test fun `no screen declares a stepper of its own`() {
        val allowed = setOf("KalStepper", "StepperPill", "NumberStepper", "LabelledNumberStepper", "MetricStepper", "TrackedStepper")
        val declared = File("src/main/java").walkTopDown().filter { it.extension == "kt" }
            .flatMap { file -> Regex("""fun (\w*Stepper\w*)\(""").findAll(file.readText()).map { it.groupValues[1] } }
            .filter { it !in allowed }.toList()
        assertEquals(emptyList<String>(), declared)
    }
}
