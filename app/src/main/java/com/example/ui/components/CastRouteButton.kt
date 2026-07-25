package com.example.ui.components

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.mediarouter.app.MediaRouteButton
import androidx.mediarouter.media.MediaControlIntent
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.example.ui.theme.AppleMusicRed
import com.example.ui.theme.AppleMusicTextSecondary

@Composable
fun CastRouteButton(
    modifier: Modifier = Modifier,
    tint: Color = AppleMusicRed
) {
    val context = LocalContext.current
    var isConnected by remember { mutableStateOf(false) }

    val selector = remember {
        MediaRouteSelector.Builder()
            .addControlCategory(MediaControlIntent.CATEGORY_REMOTE_PLAYBACK)
            .addControlCategory(MediaControlIntent.CATEGORY_LIVE_AUDIO)
            .build()
    }

    DisposableEffect(context) {
        val router = MediaRouter.getInstance(context)
        val callback = object : MediaRouter.Callback() {
            override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo) {
                if (!route.isDefault) {
                    isConnected = true
                }
            }

            override fun onRouteUnselected(router: MediaRouter, route: MediaRouter.RouteInfo) {
                isConnected = false
            }
        }

        router.addCallback(selector, callback, MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY)
        onDispose {
            router.removeCallback(callback)
        }
    }

    var createFailed by remember { mutableStateOf(false) }

    if (createFailed) {
        IconButton(
            onClick = {
                try {
                    val router = MediaRouter.getInstance(context)
                    val dialog = androidx.mediarouter.app.MediaRouteChooserDialogFragment()
                    dialog.routeSelector = selector
                    if (context is androidx.fragment.app.FragmentActivity) {
                        dialog.show(context.supportFragmentManager, "MediaRouteChooserDialogFragment")
                    }
                } catch (e: Throwable) {
                    e.printStackTrace()
                }
            },
            modifier = modifier.testTag("media_cast_button")
        ) {
            Icon(
                imageVector = if (isConnected) Icons.Default.CastConnected else Icons.Default.Cast,
                contentDescription = "Cast Route",
                tint = tint
            )
        }
    } else {
        AndroidView(
            factory = { ctx ->
                try {
                    val themedContext = ContextThemeWrapper(ctx, com.example.R.style.Theme_CastButton)
                    MediaRouteButton(themedContext).apply {
                        routeSelector = selector
                    }
                } catch (e: Throwable) {
                    createFailed = true
                    android.view.View(ctx)
                }
            },
            modifier = modifier
                .size(36.dp)
                .testTag("media_cast_button")
        )
    }
}

