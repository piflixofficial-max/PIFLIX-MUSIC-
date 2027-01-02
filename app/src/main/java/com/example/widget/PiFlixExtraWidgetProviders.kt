package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

class PiFlixVerticalNavWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderVerticalNav(context, manager, it) }
    }
}

class PiFlixMixesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderMixesCard(context, manager, it) }
    }
}

class PiFlixDialWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderDialCard(context, manager, it) }
    }
}

class PiFlixPreferencesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderPreferencesCard(context, manager, it) }
    }
}

class PiFlixQueuePillWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderQueuePill(context, manager, it) }
    }
}

class PiFlixWaveformWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderWaveformPill(context, manager, it) }
    }
}

class PiFlixStatsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderStatsCard(context, manager, it) }
    }
}

class PiFlixFavoritesWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderFavoritesCard(context, manager, it) }
    }
}

class PiFlixAudioStatusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderAudioStatusCard(context, manager, it) }
    }
}

class PiFlixHeroCardWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetRenderers.renderHeroCard(context, manager, it) }
    }
}
