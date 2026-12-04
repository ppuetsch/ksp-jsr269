package org.example.signatures

/*
 * Not mapped: compiled only so that its class file signatures can be compared (javap)
 * with the Java view the KSP adapter derives, see TypeMappingTest in the processor project.
 */

open class Item

class FinalItem

abstract class Sample<T : Comparable<T>> {
    var count: Int = 0
    var optionalCount: Int? = null
    var flags: BooleanArray = booleanArrayOf()
    var names: Array<String> = emptyArray()
    var numbers: List<Int> = emptyList()
    var nested: Map<String, List<Item>> = emptyMap()
    val readOnlyNested: Map<String, List<Item>> = emptyMap()
    private var privateList: List<Item> = emptyList()
    lateinit var lateList: List<Item>

    @JvmField var exposedList: List<Item> = emptyList()
    var finalItems: List<FinalItem> = emptyList()
    var suppressed: @JvmSuppressWildcards List<Item> = emptyList()
    var comparator: Comparator<Item>? = null
    var arrayList: ArrayList<Item> = ArrayList()
    var anything: Any? = null
    val readOnly: Long = 0
    var isActive: Boolean = false
    var generic: T? = null

    abstract fun compute(
        items: List<Item>,
        vararg codes: String,
    ): Map<String, Item>

    fun numbers(vararg values: Int): Int = values.size

    fun nothing() {}

    fun <R : Item> pick(candidates: Collection<R>): R? = null

    fun nullable(value: Double?): Double = value ?: 0.0

    fun usePrivate() = privateList
}
