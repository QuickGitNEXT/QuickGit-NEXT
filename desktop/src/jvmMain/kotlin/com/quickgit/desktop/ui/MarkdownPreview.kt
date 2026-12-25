package com.quickgit.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.quickgit.markdown.MarkdownHost
import com.quickgit.markdown.MarkdownView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/** Where a previewed file lives, used to resolve relative links and images. */
sealed interface MarkdownOrigin {
    data class Local(val repoRoot: String, val filePath: String) : MarkdownOrigin
    data class Remote(val owner: String, val repo: String, val ref: String, val filePath: String) : MarkdownOrigin
}

private const val MAX_IMAGE_BYTES = 5 * 1024 * 1024

private fun hasScheme(s: String) = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(s)

private fun resolveRemote(base: String, filePath: String, target: String): String? = runCatching {
    val dir = if (target.startsWith("/")) "" else filePath.substringBeforeLast('/', "")
    val path = listOf(dir, target.trimStart('/')).filter { it.isNotEmpty() }.joinToString("/")
    URI(base).resolve(path.replace(" ", "%20")).toString()
}.getOrNull()

private fun imageBytes(origin: MarkdownOrigin, src: String): ByteArray? {
    var url = src
    if (!hasScheme(src)) {
        when (origin) {
            is MarkdownOrigin.Local -> {
                val root = File(origin.repoRoot).canonicalFile
                val dir = if (src.startsWith("/")) root
                else File(root, origin.filePath).parentFile ?: root
                // Never follow "../" out of the repository.
                return File(dir, src.trimStart('/').substringBefore('?')).canonicalFile
                    .takeIf {
                        it.path.startsWith(root.path + File.separator) && it.isFile &&
                            it.length() <= MAX_IMAGE_BYTES
                    }?.readBytes()
            }
            is MarkdownOrigin.Remote -> url = resolveRemote(
                "https://raw.githubusercontent.com/${origin.owner}/${origin.repo}/${origin.ref}/",
                origin.filePath, src
            ) ?: return null
        }
    }
    if (!url.startsWith("http")) return null
    // Skia cannot reliably draw SVG badges; shields.io offers the same badge as PNG.
    url = url.replace("://img.shields.io/", "://raster.shields.io/")
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.connectTimeout = 10_000
    connection.readTimeout = 10_000
    return connection.inputStream.use { input ->
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > MAX_IMAGE_BYTES) return@use null
        }
        out.toByteArray()
    }
}

@Composable
fun MarkdownPreview(
    source: String,
    origin: MarkdownOrigin,
    highlight: (code: String, language: String) -> androidx.compose.ui.text.AnnotatedString,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val host = MarkdownHost(
        image = { src, alt, onClick ->
            // null = loading or failed; both show the alt text.
            val bitmap by produceState<ImageBitmap?>(null, src, origin) {
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        imageBytes(origin, src)?.let {
                            org.jetbrains.skia.Image.makeFromEncoded(it).toComposeImageBitmap()
                        }
                    }.getOrNull()
                }
            }
            val click = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            val loaded = bitmap
            if (loaded == null) {
                Text("[${alt.ifBlank { "image" }}]", click, style = MaterialTheme.typography.bodySmall)
            } else {
                Image(loaded, alt, click.heightIn(max = 320.dp), contentScale = ContentScale.Inside)
            }
        },
        highlight = { code, language -> highlight(code, language) },
        openLink = { link ->
            val url = when {
                hasScheme(link) -> link.takeIf { it.startsWith("http") || it.startsWith("mailto:") }
                link.startsWith("#") -> null
                origin is MarkdownOrigin.Remote -> resolveRemote(
                    "https://github.com/${origin.owner}/${origin.repo}/blob/${origin.ref}/",
                    origin.filePath, link
                )
                else -> null
            }
            url?.let { runCatching { uriHandler.openUri(it) } }
        }
    )
    MarkdownView(source, host, modifier)
}
