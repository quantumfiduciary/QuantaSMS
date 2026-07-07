package org.quanta.messages.helpers

import android.content.Context
import org.quanta.messages.extensions.config

object QuickTemplateStore {
    fun getTemplates(context: Context): List<String> = context.config.quickTemplates.toList()

    fun addTemplate(context: Context, template: String) {
        context.config.quickTemplates = context.config.quickTemplates.plus(template)
    }

    fun removeTemplate(context: Context, template: String) {
        context.config.quickTemplates = context.config.quickTemplates.minus(template)
    }
}
