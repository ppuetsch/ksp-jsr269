package org.example.android.routing

import android.app.Activity
import android.content.Context
import com.alibaba.android.arouter.facade.Postcard
import com.alibaba.android.arouter.facade.annotation.Autowired
import com.alibaba.android.arouter.facade.annotation.Interceptor
import com.alibaba.android.arouter.facade.annotation.Route
import com.alibaba.android.arouter.facade.callback.InterceptorCallback
import com.alibaba.android.arouter.facade.template.IInterceptor
import com.alibaba.android.arouter.facade.template.IProvider

/** A screen other modules open by its path, with the parameters ARouter injects from the intent. */
@Route(path = "/shop/cart", extras = 1)
class CartActivity : Activity() {
    @JvmField
    @Autowired
    var couponCode: String? = null

    @JvmField
    @Autowired(name = "items", required = true)
    var itemCount: Int = 0

    @JvmField
    @Autowired(desc = "ship the same day")
    var express: Boolean = false

    @JvmField
    @Autowired
    var checkout: CheckoutService? = null
}

@Route(path = "/account/profile", name = "Profile", priority = 2)
class ProfileActivity : Activity()

interface CheckoutService : IProvider {
    fun total(): Long
}

@Route(path = "/shop/checkout", name = "Checkout")
class DefaultCheckoutService : CheckoutService {
    override fun total(): Long = 0

    override fun init(context: Context?) = Unit
}

@Interceptor(priority = 5, name = "login")
class LoginInterceptor : IInterceptor {
    override fun process(
        postcard: Postcard?,
        callback: InterceptorCallback?,
    ) {
        callback?.onContinue(postcard)
    }

    override fun init(context: Context?) = Unit
}
