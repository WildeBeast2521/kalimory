package io.github.gonbei774.calisthenicsmemory.ui.screens

/** One accepted problem: where it shows, how its text starts, and why it is accepted for now. */
internal data class KnownProblem(val screen: String, val locale: String, val start: String, val reason: String)

/**
 * Problems the catalogue audit reports that are accepted until the redesign slice that removes
 * them. The list may only shrink: a new defect is fixed, never added here, and an entry that no
 * longer occurs fails [ScreenCatalogueTest] until it is deleted.
 */
internal object ScreenCatalogueKnown {
    private const val TOP_BAR = "The collapsed copy of the title in CalmTopBar is one line beside the action: replaced by the compact top bar (Phase 2)"

    val all = listOf(
        KnownProblem("ProgramEdit", "de", "\"Programm bearbeiten\" is shortened", TOP_BAR),
        KnownProblem("ProgramEdit", "ru", "\"Изменить программу\" is shortened", TOP_BAR),
        KnownProblem("IntervalEdit", "de", "\"Neues Intervall\" is shortened", TOP_BAR),
        KnownProblem("IntervalEdit", "ru", "\"Новый интервал\" is shortened", TOP_BAR),
        KnownProblem("CsvDataManagement", "de", "\"Teilweise Datenverwaltung (CSV)\" is shortened", TOP_BAR),
        KnownProblem("Workout", "ar", "\"تمرين\" is cut off", "Arabic title in the Workout header: not yet diagnosed; the run-screens slice rebuilds that header"),
        KnownProblem("ProgramExecution", "ar", "\"60 ث\" loses words", "Arabic rest unit beside a stepper: not yet diagnosed; the program-overview slice rebuilds the stepper"),
    )

    fun matching(screen: String, locale: String) = all.filter { it.screen == screen && it.locale == locale }
}
