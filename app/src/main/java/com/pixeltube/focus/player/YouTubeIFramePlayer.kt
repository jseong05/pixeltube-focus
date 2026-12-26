package com.pixeltube.focus.player

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Embedded YouTube IFrame Player API inside a WebView.
 * Uses explicit origin matching + error listener + fallback button to open in YouTube if embedding is blocked.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeIFramePlayer(
    videoId: String,
    isPlaying: Boolean,
    playbackRate: Float,
    seekCommandSeq: Long,
    pendingSeekSec: Int?,
    onStateChanged: (isPlaying: Boolean) -> Unit,
    onProgress: (positionSec: Int, durationSec: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var embedErrorCode by remember(videoId) { mutableStateOf<Int?>(null) }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
            addJavascriptInterface(
                PlayerJsBridge(
                    onStateChanged = onStateChanged,
                    onProgress = onProgress,
                    onError = { code -> embedErrorCode = code }
                ),
                "PixelTubeBridge"
            )
        }
    }

    LaunchedEffect(videoId) {
        embedErrorCode = null
        webView.loadDataWithBaseURL(
            "https://www.youtube.com",
            buildIframeHtml(videoId),
            "text/html",
            "UTF-8",
            null
        )
    }

    LaunchedEffect(isPlaying) {
        val js = if (isPlaying) "window.ptPlay && window.ptPlay();" else "window.ptPause && window.ptPause();"
        webView.evaluateJavascript(js, null)
    }

    LaunchedEffect(playbackRate) {
        webView.evaluateJavascript("window.ptSetRate && window.ptSetRate($playbackRate);", null)
    }

    LaunchedEffect(seekCommandSeq) {
        if (pendingSeekSec != null) {
            webView.evaluateJavascript("window.ptSeekTo && window.ptSeekTo($pendingSeekSec);", null)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webView.removeJavascriptInterface("PixelTubeBridge")
            webView.destroy()
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        if (embedErrorCode == null) {
            AndroidView(
                factory = { webView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val reason = when (embedErrorCode) {
                101, 150 -> "이 영상은 소유자가 외부 앱 임베드 재생을 막아뒀어."
                153 -> "플레이어 설정(Referer) 문제로 재생이 차단됐어."
                100 -> "영상을 찾을 수 없거나 비공개 상태야."
                else -> "임베드 재생 오류 (코드: $embedErrorCode)"
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = reason,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://www.youtube.com/watch?v=$videoId")
                        )
                        context.startActivity(intent)
                    },
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text("YouTube에서 열기")
                }
            }
        }
    }
}

private class PlayerJsBridge(
    private val onStateChanged: (Boolean) -> Unit,
    private val onProgress: (Int, Int) -> Unit,
    private val onError: (Int) -> Unit
) {
    @JavascriptInterface
    fun onPlayerState(stateCode: Int) {
        onStateChanged(stateCode == 1)
    }

    @JavascriptInterface
    fun onTimeUpdate(positionSec: Int, durationSec: Int) {
        onProgress(positionSec, durationSec)
    }

    @JavascriptInterface
    fun onPlayerError(errorCode: Int) {
        onError(errorCode)
    }
}

private fun buildIframeHtml(videoId: String): String = """
    <!DOCTYPE html>
    <html>
      <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
        <meta name="referrer" content="strict-origin-when-cross-origin">
        <style>
          html, body { margin: 0; padding: 0; background: #000; width: 100%; height: 100%; overflow: hidden; }
          #player { width: 100%; height: 100%; }
        </style>
      </head>
      <body>
        <div id="player"></div>
        <script src="https://www.youtube.com/iframe_api"></script>
        <script>
          var player;
          function onYouTubeIframeAPIReady() {
            player = new YT.Player('player', {
              videoId: '$videoId',
              host: 'https://www.youtube.com',
              playerVars: {
                autoplay: 1,
                controls: 1,
                playsinline: 1,
                rel: 0,
                modestbranding: 1,
                origin: 'https://www.youtube.com'
              },
              events: {
                onStateChange: function(e) {
                  if (window.PixelTubeBridge) {
                    window.PixelTubeBridge.onPlayerState(e.data);
                  }
                },
                onError: function(e) {
                  if (window.PixelTubeBridge) {
                    window.PixelTubeBridge.onPlayerError(e.data);
                  }
                }
              }
            });
            setInterval(function() {
              if (player && player.getCurrentTime && window.PixelTubeBridge) {
                var pos = Math.floor(player.getCurrentTime() || 0);
                var dur = Math.floor(player.getDuration ? (player.getDuration() || 0) : 0);
                window.PixelTubeBridge.onTimeUpdate(pos, dur);
              }
            }, 1000);
          }
          window.ptPlay = function() { if (player && player.playVideo) player.playVideo(); };
          window.ptPause = function() { if (player && player.pauseVideo) player.pauseVideo(); };
          window.ptSeekTo = function(sec) { if (player && player.seekTo) player.seekTo(sec, true); };
          window.ptSetRate = function(rate) { if (player && player.setPlaybackRate) player.setPlaybackRate(rate); };
        </script>
      </body>
    </html>
""".trimIndent()
