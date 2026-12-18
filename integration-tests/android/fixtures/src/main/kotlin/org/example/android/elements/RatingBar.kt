package org.example.android.elements

import android.content.Context
import android.view.View
import com.lynx.react.bridge.Callback
import com.lynx.react.bridge.ReadableMap
import com.lynx.tasm.behavior.LynxBehavior
import com.lynx.tasm.behavior.LynxContext
import com.lynx.tasm.behavior.LynxProp
import com.lynx.tasm.behavior.LynxUIMethod
import com.lynx.tasm.behavior.ui.LynxUI

/** A custom Lynx element written in Kotlin: properties the page sets and a method it calls. */
@LynxBehavior(tagName = ["x-rating-bar"])
class RatingBar(
    context: LynxContext,
) : LynxUI<View>(context) {
    private var value = 0f
    private var maximum = 5
    private var label: String? = null
    private var readOnly = false

    override fun createView(context: Context): View = View(context)

    @LynxProp(name = "value", defaultFloat = 0f)
    fun setValue(value: Float) {
        this.value = value
    }

    @LynxProp(name = "max", defaultInt = 5)
    fun setMaximum(maximum: Int) {
        this.maximum = maximum
    }

    @LynxProp(name = "label")
    fun setLabel(label: String?) {
        this.label = label
    }

    @LynxProp(name = "read-only", defaultBoolean = false)
    fun setReadOnly(readOnly: Boolean) {
        this.readOnly = readOnly
    }

    @LynxUIMethod
    fun reset(
        params: ReadableMap,
        callback: Callback,
    ) {
        value = 0f
        callback.invoke(0)
    }
}
