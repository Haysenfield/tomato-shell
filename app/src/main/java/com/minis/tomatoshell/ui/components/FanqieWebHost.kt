package com.minis.tomatoshell.ui.components

import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.minis.tomatoshell.web.WebSession
import kotlin.math.abs

/**
 * 把 [WebSession] 里的 WebView 挂进 Compose。
 * 关键点：离开界面时只从父容器摘掉，不销毁，返回时滚动位置和登录态都还在。
 */
@Composable
fun FanqieWebHost(
    session: WebSession,
    modifier: Modifier = Modifier,
    onTap: (() -> Unit)? = null,
) {
    val currentOnTap by rememberUpdatedState(onTap)

    DisposableEffect(session.web) {
        onDispose {
            (session.web.parent as? ViewGroup)?.removeView(session.web)
        }
    }

    LaunchedEffect(onTap != null) {
        if (onTap == null) {
            session.web.setOnTouchListener(null)
        } else {
            session.web.setOnTouchListener(object : View.OnTouchListener {
                private var downX = 0f
                private var downY = 0f
                private var downAt = 0L

                override fun onTouch(v: View, event: MotionEvent): Boolean {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            downX = event.x
                            downY = event.y
                            downAt = System.currentTimeMillis()
                        }
                        MotionEvent.ACTION_UP -> {
                            val dx = abs(event.x - downX)
                            val dy = abs(event.y - downY)
                            val dt = System.currentTimeMillis() - downAt
                            if (dx < 24f && dy < 24f && dt < 320) currentOnTap?.invoke()
                        }
                    }
                    return false
                }
            })
        }
    }

    AndroidView(
        factory = { session.web },
        modifier = modifier,
    )
}
