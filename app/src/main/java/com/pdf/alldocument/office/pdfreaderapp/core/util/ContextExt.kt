package com.pdf.alldocument.office.pdfreaderapp.core.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Unwraps [ContextWrapper] chains to find the hosting [Activity], if any.
 */
fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
