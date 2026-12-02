package com.sethy.easypay.ui.bridge

import android.net.Uri
import android.webkit.WebMessage
import android.webkit.WebMessagePort
import android.webkit.WebView
import androidx.compose.ui.graphics.Color
import com.sethy.easypay.design.OverlayBackground

private const val ToolbarThemeMessage = "easypay:toolbar-theme"
private val ToolbarColorHex = Regex("[0-9a-fA-F]{6}")

internal class StoreToolbarTheme(
    private val trustedStore: Uri,
    private val onColorChanged: (Color) -> Unit
) {
    private var receiver: WebMessagePort? = null
    private var documentGeneration = 0

    fun observe(webView: WebView) {
        if (!isTrusted(webView)) return
        disconnect()
        val generation = documentGeneration
        webView.evaluateJavascript(ObserveToolbarColor) { ready ->
            if (generation != documentGeneration || ready != "true" || !isTrusted(webView)) {
                return@evaluateJavascript
            }
            val (nativePort, pagePort) = webView.createWebMessageChannel()
            receiver = nativePort
            nativePort.setWebMessageCallback(object : WebMessagePort.WebMessageCallback() {
                override fun onMessage(port: WebMessagePort, message: WebMessage) {
                    if (receiver !== port || !isTrusted(webView)) return
                    val color = message.data ?: return
                    when {
                        color.isEmpty() -> onColorChanged(OverlayBackground)
                        ToolbarColorHex.matches(color) -> onColorChanged(Color(0xFF000000.toInt() or color.toInt(16)))
                    }
                }
            })
            webView.postWebMessage(WebMessage(ToolbarThemeMessage, arrayOf(pagePort)), trustedStore)
        }
    }

    fun disconnect() {
        documentGeneration++
        receiver?.close()
        receiver = null
    }

    private fun isTrusted(webView: WebView): Boolean =
        webView.url?.let { Uri.parse(it).hasSameOriginAs(trustedStore) } == true
}

private val ObserveToolbarColor = """
    (() => {
      window.easyPayStopToolbarTheme?.();
      const root = document.documentElement;
      const theme = matchMedia("(prefers-color-scheme: dark)");
      const canvas = document.createElement("canvas");
      canvas.width = canvas.height = 1;
      const pixel = canvas.getContext("2d", { willReadFrequently: true });
      let port;
      let previousColor;

      function toHex(color) {
        if (!pixel || !CSS.supports("color", color)) return null;
        pixel.clearRect(0, 0, 1, 1);
        pixel.fillStyle = color;
        pixel.fillRect(0, 0, 1, 1);
        const rgba = pixel.getImageData(0, 0, 1, 1).data;
        return rgba[3] === 255
          ? Array.from(rgba.slice(0, 3), value => value.toString(16).padStart(2, "0")).join("")
          : null;
      }

      function update() {
        const candidates = [];
        if (document.body) candidates.push(getComputedStyle(document.body).backgroundColor);
        candidates.push(getComputedStyle(root).backgroundColor);
        for (const meta of document.querySelectorAll('meta[name="theme-color"]')) {
          if (!meta.media || matchMedia(meta.media).matches) candidates.push(meta.content);
        }
        const color = candidates.map(toHex).find(Boolean) || "";
        if (color === previousColor) return;
        previousColor = color;
        port.postMessage(color);
      }

      const observer = new MutationObserver(update);
      function connect(event) {
        if (event.data !== "$ToolbarThemeMessage" || event.ports.length !== 1) return;
        window.removeEventListener("message", connect);
        port = event.ports[0];
        const attributes = { attributes: true, attributeFilter: ["class", "style", "data-theme"] };
        observer.observe(root, attributes);
        if (document.body) observer.observe(document.body, attributes);
        if (document.head) observer.observe(document.head, {
          childList: true, subtree: true, attributes: true, attributeFilter: ["content", "media"]
        });
        theme.addEventListener("change", update);
        update();
      }

      function stop() {
        window.removeEventListener("message", connect);
        window.removeEventListener("pagehide", stop);
        theme.removeEventListener("change", update);
        observer.disconnect();
        port?.close();
      }

      window.easyPayStopToolbarTheme = stop;
      window.addEventListener("message", connect);
      window.addEventListener("pagehide", stop);
      return true;
    })();
""".trimIndent()
