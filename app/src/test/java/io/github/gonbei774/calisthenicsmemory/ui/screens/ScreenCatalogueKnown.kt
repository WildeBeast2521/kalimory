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
        // Found when pseudo-locales were added: en-XA is long accented text, ar-XB is mirrored text.
        KnownProblem("Create", "en-rXA", "\"[Éхéŕçîšéš åñð ĝŕöûþš", TOP_BAR),
        KnownProblem("Create", "en-rXA", "\"[»1« éхéŕçîšé", "A group row's exercise count is cut beside the chevron; the row is rebuilt as ListRow (Phase 2)"),
        KnownProblem("Workout", "en-rXA", "\"[Ŵöŕķöûţ", "The hand-made Workout header; replaced by the compact CalmTopBar (Phase 2)"),
        KnownProblem("ProgramEdit", "en-rXA", "\"[Éðîţ þŕöĝŕåḿ", TOP_BAR),
        KnownProblem("ProgramEdit", "en-rXA", "\"[Ŕéšţ »60« š", "The rest value and unit in a program row are cut; the row is rebuilt as ListRow with a non-breaking unit (Phase 3)"),
        KnownProblem("IntervalEdit", "en-rXA", "\"[Ñéŵ îñţéŕVåļ", TOP_BAR),
        KnownProblem("IntervalEdit", "en-rXA", "\"[ŕöûñðš", "The rounds label is cut beside its stepper; rebuilt with MetricStepper (Phase 2)"),
        KnownProblem("Catalogue", "en-rXA", "\"[Éхéŕçîšé çåţåļöĝûé", TOP_BAR),
        KnownProblem(
            "BodyWeight", "en-rXA", "\"[Åðð ɓöðý ŵéîĝĥţ",
            "The empty state's action label is reported cut off at 200 % in en-XA on this screen only; the same label passes in EmptyStateTest at 100 % and 200 %. Not yet diagnosed (Phase 3 body weight slice)",
        ),
        KnownProblem("CommunityShareExport", "ar-rXB", "\"\u200F\u202EProgram", "ar-XB wraps labels in directional marks that the width check may count; real Arabic passes. Not yet confirmed on a device"),
        KnownProblem("CommunityShareExport", "ar-rXB", "\"\u200F\u202EInterval", "Same as above"),
        KnownProblem("CommunityShareExport", "ar-rXB", "\"\u200F\u202EExercise", "Same as above"),
    )

    fun matching(screen: String, locale: String) = all.filter { it.screen == screen && it.locale == locale }
}
