package com.example.persianclock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.layer.*
import androidx.compose.ui.unit.dp

/**
 * ناوبری پنج‌تایی روزنگار: خانه، تقویم، رویدادها، یادآورها، تنظیمات.
 * «فعالیت‌ها» و «نشان‌ها» از کارت‌های دسترسی سریع صفحه خانه باز می‌شوند (sub = 1 یا 2).
 */
@Composable
fun AppRoot(store: SettingsStore) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var sub by rememberSaveable { mutableStateOf(0) }
    val backdrop = rememberGraphicsLayer()
    val items = listOf(
        NavItem("خانه", RIcons.Home),
        NavItem("تقویم", RIcons.Calendar),
        NavItem("رویدادها", RIcons.Events),
        NavItem("یادآورها", RIcons.Bell),
        NavItem("تنظیمات", RIcons.Settings)
    )
    BackHandler(enabled = sub != 0 || tab != 0) { if (sub != 0) sub = 0 else tab = 0 }

    Box(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalNavInset provides 104.dp) {
            Box(
                Modifier.fillMaxSize().drawWithContent {
                    backdrop.record { this@drawWithContent.drawContent() }
                    drawLayer(backdrop)
                }
            ) {
                AnimatedContent(
                    targetState = tab * 10 + sub,
                    transitionSpec = {
                        val fwd = targetState / 10 > initialState / 10 ||
                            (targetState / 10 == initialState / 10 && targetState > initialState)
                        (slideInHorizontally(tween(320)) { w -> if (fwd) -w / 6 else w / 6 } + fadeIn(tween(280))) togetherWith
                            (slideOutHorizontally(tween(260)) { w -> if (fwd) w / 6 else -w / 6 } + fadeOut(tween(200)))
                    },
                    label = "page"
                ) { key ->
                    val t = key / 10
                    when (key % 10) {
                        1 -> ActivitiesScreen(onBack = { sub = 0 })
                        2 -> MarkersScreen(onBack = { sub = 0 })
                        else -> when (t) {
                            0 -> HomeScreen(
                                store,
                                onCalendar = { tab = 1 },
                                onActivities = { sub = 1 },
                                onMarkers = { sub = 2 }
                            )
                            1 -> CalendarScreen(store)
                            2 -> EventsScreen(store)
                            3 -> RemindersScreen()
                            else -> SettingsScreen(store)
                        }
                    }
                }
            }
        }
        GlassNavBar(
            items = items,
            selected = tab,
            onSelect = { sub = 0; tab = it },
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.BottomCenter).padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
        )
    }
}
