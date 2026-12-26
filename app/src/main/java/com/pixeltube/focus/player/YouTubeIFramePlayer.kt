package com.pixeltube.focus.player

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Embedded YouTube IFrame Player API inside a WebView.
 * Bridges playback state and seek commands to [PlaybackController].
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
    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            webChromeClient = WebChromeClient()
            webViewClient = WebViewClient()
            addJavascriptInterface(
                PlayerJsBridge(onStateChanged, onProgress),
                "PixelTubeBridge"
            )
        }
    }

    LaunchedEffect(videoId) {
        webView.loadDataWithBaseURL(
            "https://www.youtube-nocookie.com",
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

    AndroidView(
        factory = { webView },
        modifier = modifier
    )
}

private class PlayerJsBridge(
    private val onStateChanged: (Boolean) -> Unit,
    private val onProgress: (Int, Int) -> Unit
) {
    @JavascriptInterface
    fun onPlayerState(stateCode: Int) {
        // YT.PlayerState.PLAYING == 1
        onStateChanged(stateCode == 1)
    }

    @JavascriptInterface
    fun onTimeUpdate(positionSec: Int, durationSec: Int) {
        onProgress(positionSec, durationSec)
    }
}

private fun buildIframeHtml(videoId: String): String = """
    <!DOCTYPE html>
    <html>
      <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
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
              host: 'https://www.youtube-nocookie.com',
              playerVars: {
                autoplay: 1,
                controls: 1,
                playsinline: 1,
                rel: 0,
                modestbranding: 1
              },
              events: {
                onStateChange: function(e) {
                  if (window.PixelTubeBridge) {
                    window.PixelTubeBridge.onPlayerState(e.data);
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
