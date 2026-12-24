package io.github.gonbei774.calisthenicsmemory.data

import androidx.annotation.StringRes
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStepText
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.data.catalogue.EquipmentFit
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainProgress

/**
 * One place in a day: the catalogue steps that can fill it, the preferred one first. The last needs no
 * equipment, so every slot can always be filled (nothing is locked). Two slots make a superset.
 */
class StarterItem(val slots: List<List<String>>)

/** A program made from this day; [name] null means the day takes the starter's own name. */
class StarterDay(@StringRes val name: Int?, val items: List<StarterItem>)

/** A ready-made set of programs built from the catalogue. Each day is added as an ordinary program. */
class StarterProgram(val id: String, @StringRes val name: Int, @StringRes val forWhom: Int, val days: List<StarterDay>)

/** A day with its steps chosen for the equipment owned, ready to be saved as a program. */
class ResolvedStarter(val name: String, val items: List<List<Pair<CatalogueStep, CatalogueStepText>>>)

object StarterPrograms {
    private fun one(vararg steps: String) = StarterItem(listOf(steps.toList()))
    private fun pair(first: List<String>, second: List<String>) = StarterItem(listOf(first, second))

    val all: List<StarterProgram> = listOf(
        StarterProgram(
            "full_body", R.string.starter_full_body_name, R.string.starter_full_body_for,
            listOf(
                StarterDay(
                    null,
                    listOf(
                        one("squat.full"),
                        one("push.knee"),
                        one("row.incline", "band_pull.door_row", "floor_pull.w_pull"),
                        one("hinge.bridge"),
                        one("core.plank"),
                    ),
                ),
            ),
        ),
        StarterProgram(
            "ppl", R.string.starter_ppl_name, R.string.starter_ppl_for,
            listOf(
                StarterDay(
                    R.string.starter_day_push,
                    listOf(one("push.full"), one("vpush.pike"), one("dip.bench", "triceps.close_knee"), one("plank_ramp.shoulder_tap")),
                ),
                StarterDay(
                    R.string.starter_day_pull,
                    listOf(
                        one("pull.negative", "floor_pull.lat_pull"),
                        one("row.incline", "band_pull.door_row", "floor_pull.y_raise"),
                        one("back_ext.superman"),
                        one("leg_raise.lying_knee"),
                    ),
                ),
                StarterDay(
                    R.string.starter_day_legs,
                    listOf(one("squat.split"), one("lunge.reverse"), one("hinge.single_bridge"), one("calf.two_leg"), one("side.plank")),
                ),
            ),
        ),
        StarterProgram(
            "superset", R.string.starter_superset_name, R.string.starter_superset_for,
            listOf(
                StarterDay(
                    null,
                    listOf(
                        pair(listOf("push.full"), listOf("row.horizontal", "band_pull.door_row", "floor_pull.y_raise")),
                        one("squat.split"),
                        one("hinge.single_bridge"),
                        one("core.hollow_tuck"),
                    ),
                ),
            ),
        ),
        StarterProgram(
            "mobility", R.string.starter_mobility_name, R.string.starter_mobility_for,
            listOf(
                StarterDay(
                    null,
                    listOf(
                        one("mobility_prep_upper.cat_cow"),
                        one("hip_mobility.supported_sit"),
                        one("ankle_mobility.squat_shift"),
                        one("flex_lower.deep_squat"),
                        one("stretch_lower.lying_hamstring"),
                        one("stretch_upper.cross_body"),
                    ),
                ),
            ),
        ),
    )

    /**
     * The first step of [slot] that is offered and fits what is owned. An unset profile counts as owning
     * nothing, so a starter never asks a newcomer for a pull-up bar; the last step always fits.
     */
    fun resolve(slot: List<String>, owned: Set<Equipment>?): CatalogueStep {
        val have = owned ?: emptySet()
        val steps = slot.map { requireNotNull(Catalogue.step(it)) { "unknown catalogue step $it" } }
        return steps.firstOrNull { !it.retired && EquipmentFit.fits(it, have) } ?: steps.last()
    }

    /**
     * The steps of [day], in its shape, moved to where the user stands in [progress]. A slot keeps the
     * starter's own step when none of its chains was trained, or when the day already holds the new step.
     */
    fun atYourStep(day: StarterDay, owned: Set<Equipment>?, progress: List<ChainProgress>): List<List<CatalogueStep>> {
        val trained = progress.filter { it.lastSession != null }.associateBy { it.chain.id }
        val taken = day.items.flatMap { it.slots }.map { resolve(it, owned) }.toMutableSet()
        return day.items.map { item ->
            item.slots.map { slot ->
                val own = resolve(slot, owned)
                // Only chains the starter prefers to its own choice, then that one: never a lesser alternative.
                slot.take(slot.indexOf(own.id) + 1)
                    .firstNotNullOfOrNull { id -> trained[Catalogue.step(id)!!.chainId]?.let { yourStep(it, owned) } }
                    ?.takeIf { taken.add(it) } ?: own
            }
        }
    }

    /**
     * The step being worked, or the next one once its standard is met, as suggestions have it; an easier
     * one when that needs something not owned. With no profile, what the trained step needs is at hand.
     */
    private fun yourStep(progress: ChainProgress, owned: Set<Equipment>?): CatalogueStep? {
        val have = owned ?: progress.step.equipment
        val target = progress.next?.takeIf { progress.mastered } ?: progress.step
        val steps = progress.chain.steps
        return steps.take(steps.indexOf(target) + 1).lastOrNull { !it.retired && EquipmentFit.fits(it, have) }
    }
}
