package io.github.gonbei774.calisthenicsmemory.data

import androidx.annotation.StringRes
import io.github.gonbei774.calisthenicsmemory.R

/** The picture a tour page draws. Each value has one small scene in `ReleaseTourScenes.kt`. */
enum class TourVisual { SUPERSET, TARGET_WHY, CLIMB, EXERCISE_PAGE, WEEKLY_REVIEW, BODY_MAP, YEAR, EQUIPMENT, BODY_WEIGHT, EFFORT, NEW_LOOK, FOLDER_SYNC }

/**
 * One page of the release tour: what a feature is, how it works and how to use it.
 *
 * To add a page for a release: add an entry below with its strings (`tour_<id>_title`, `_what`, `_how`,
 * `_use`, in every locale) and, for a new picture, a [TourVisual] and its scene. [issues] are the
 * ROADMAP issues the page covers; `ReleaseTourTest` fails when a ticked item of a toured
 * milestone is neither covered here nor listed in [ReleaseTour.notToured].
 */
data class TourEntry(
    val id: String,
    /** The ROADMAP milestone that ships it, such as "1.2". */
    val milestone: String,
    val issues: Set<Int>,
    val visual: TourVisual,
    @StringRes val title: Int,
    @StringRes val what: Int,
    @StringRes val how: Int,
    @StringRes val use: Int,
)

object ReleaseTour {
    // Newest milestone first, so the tour opened from the What's new sheet starts with what the update brought.
    val entries = listOf(
        TourEntry("folder_sync", "1.7", setOf(488), TourVisual.FOLDER_SYNC, R.string.tour_folder_sync_title, R.string.tour_folder_sync_what, R.string.tour_folder_sync_how, R.string.tour_folder_sync_use),
        TourEntry("new_look", "1.6", emptySet(), TourVisual.NEW_LOOK, R.string.tour_new_look_title, R.string.tour_new_look_what, R.string.tour_new_look_how, R.string.tour_new_look_use),
        TourEntry("day_cycles", "1.5", setOf(457), TourVisual.YEAR, R.string.tour_day_cycles_title, R.string.tour_day_cycles_what, R.string.tour_day_cycles_how, R.string.tour_day_cycles_use),
        TourEntry("schedules", "1.4", setOf(172), TourVisual.YEAR, R.string.tour_schedules_title, R.string.tour_schedules_what, R.string.tour_schedules_how, R.string.tour_schedules_use),
        TourEntry("widget", "1.4", setOf(173), TourVisual.EXERCISE_PAGE, R.string.tour_widget_title, R.string.tour_widget_what, R.string.tour_widget_how, R.string.tour_widget_use),
        TourEntry("import", "1.4", setOf(175), TourVisual.BODY_WEIGHT, R.string.tour_import_title, R.string.tour_import_what, R.string.tour_import_how, R.string.tour_import_use),
        TourEntry("todo_items", "1.4", setOf(402), TourVisual.SUPERSET, R.string.tour_todo_items_title, R.string.tour_todo_items_what, R.string.tour_todo_items_how, R.string.tour_todo_items_use),
        TourEntry("supersets", "1.3", setOf(169), TourVisual.SUPERSET, R.string.tour_supersets_title, R.string.tour_supersets_what, R.string.tour_supersets_how, R.string.tour_supersets_use),
        TourEntry("targets_why", "1.3", setOf(170), TourVisual.TARGET_WHY, R.string.tour_targets_why_title, R.string.tour_targets_why_what, R.string.tour_targets_why_how, R.string.tour_targets_why_use),
        TourEntry("climb", "1.2", setOf(161), TourVisual.CLIMB, R.string.tour_climb_title, R.string.tour_climb_what, R.string.tour_climb_how, R.string.tour_climb_use),
        TourEntry("exercise_page", "1.2", setOf(162, 163), TourVisual.EXERCISE_PAGE, R.string.tour_exercise_page_title, R.string.tour_exercise_page_what, R.string.tour_exercise_page_how, R.string.tour_exercise_page_use),
        TourEntry("weekly_review", "1.2", setOf(159), TourVisual.WEEKLY_REVIEW, R.string.tour_weekly_review_title, R.string.tour_weekly_review_what, R.string.tour_weekly_review_how, R.string.tour_weekly_review_use),
        TourEntry("body_map", "1.2", setOf(160, 275), TourVisual.BODY_MAP, R.string.tour_body_map_title, R.string.tour_body_map_what, R.string.tour_body_map_how, R.string.tour_body_map_use),
        TourEntry("year", "1.2", setOf(164), TourVisual.YEAR, R.string.tour_year_title, R.string.tour_year_what, R.string.tour_year_how, R.string.tour_year_use),
        TourEntry("equipment", "1.2", setOf(165), TourVisual.EQUIPMENT, R.string.tour_equipment_title, R.string.tour_equipment_what, R.string.tour_equipment_how, R.string.tour_equipment_use),
        TourEntry("body_weight", "1.2", setOf(276), TourVisual.BODY_WEIGHT, R.string.tour_body_weight_title, R.string.tour_body_weight_what, R.string.tour_body_weight_how, R.string.tour_body_weight_use),
        TourEntry("effort", "1.2", setOf(168), TourVisual.EFFORT, R.string.tour_effort_title, R.string.tour_effort_what, R.string.tour_effort_how, R.string.tour_effort_use),
    )

    /** ROADMAP issues that are done but need no page, each with the reason. */
    val notToured: Map<Int, String> = mapOf(
        171 to "starter programs are offered where programs are made, with nothing else to learn",
        174 to "one switch in Settings",
        176 to "one action in a program's menu",
        167 to "the design behind the other 1.3 pages, with nothing of its own to use",
        166 to "more catalogue steps, found where the catalogue already is",
        454 to "a dial that counts past the target and a Tap to start setting, found where the timer already is",
        458 to "one switch in Full backup, with its own explanation",
        278 to "search finds more, but there is no new place to learn",
    )

    /** The pages of the milestone [currentName] belongs to, and no other: 1.3.1 shows the 1.3 pages only. */
    fun entriesOf(currentName: String, all: List<TourEntry> = entries): List<TourEntry> {
        val current = milestone(currentName) ?: return emptyList()
        return all.filter { milestone(it.milestone) == current }
    }

    /**
     * The pages to show after an update: those of the installed milestone, once, when it is newer than the
     * one last seen. A null or unreadable last-seen version (an install from before the sheet existed)
     * counts as older. A patch release of the same milestone, or a downgrade, shows none, and a skipped
     * milestone's pages are not shown late (the What's new sheet lists its changes).
     */
    fun entriesFor(lastSeenName: String?, currentName: String, all: List<TourEntry> = entries): List<TourEntry> {
        val current = milestone(currentName) ?: return emptyList()
        val last = lastSeenName?.let { milestone(it) }
        return if (last == null || compare(current, last) > 0) entriesOf(currentName, all) else emptyList()
    }

    /** "1.2.1" is the milestone (1, 2); null when it is not a version. */
    private fun milestone(name: String): Pair<Int, Int>? {
        val parts = name.trim().split('.')
        val major = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minor = parts.getOrNull(1)?.toIntOrNull() ?: return null
        return major to minor
    }

    private fun compare(a: Pair<Int, Int>, b: Pair<Int, Int>): Int =
        if (a.first != b.first) a.first.compareTo(b.first) else a.second.compareTo(b.second)
}
