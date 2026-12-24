package io.github.gonbei774.calisthenicsmemory.data

/** What can be corrected on a set of a workout just done, before it is saved. */
interface EditableSet {
    var actualValue: Int
    var isSkipped: Boolean
    val previousValue: Int?
    var distanceCm: Int?
    var weightG: Int?
    var assistanceG: Int?
    var isWarmUp: Boolean
    var effortLeft: Int?
}
