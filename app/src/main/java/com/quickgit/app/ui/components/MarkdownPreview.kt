package com.quickgit.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import com.quickgit.chrome.ui.SyntaxHighlight
import com.quickgit.chrome.ui.rememberSyntaxPalette
import com.quickgit.markdown.MarkdownHost
import com.quickgit.markdown.MarkdownView
import java.io.File
import java.net.URI

/**
 * Where a previewed file lives, used to resolve relative links and images.
 * A local clone reads images from disk; a remote file resolves against github.com.
 */
sealed interface MarkdownOrigin {
    data class Local(val repoRoot: String, val filePath: String) : MarkdownOrigin
    data class Remote(val owner: String, val repo: String, val ref: String, val filePath: String) : MarkdownOrigin
}

private fun hasScheme(s: String) = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(s)

private fun resolveRemote(base: String, filePath: String, target: String): String? = runCatching {
    // A leading slash means "from the repository root", as on GitHub.
    val dir = if (target.startsWith("/")) "" else filePath.substringBeforeLast('/', "")
    val path = listOf(dir, target.trimStart('/')).filter { it.isNotEmpty() }.joinToString("/")
    URI(base).resolve(path.replace(" ", "%20")).toString()
}.getOrNull()

private fun imageModel(origin: MarkdownOrigin, src: String): Any? = when {
    src.startsWith("http://") || src.startsWith("https://") -> src
    hasScheme(src) -> null
    origin is MarkdownOrigin.Local -> {
        val root = File(origin.repoRoot).canonicalFile
        val dir = if (src.startsWith("/")) root
        else File(root, origin.filePath).parentFile ?: root
        // Never follow "../" out of the repository.
        File(dir, src.trimStart('/').substringBefore('?')).canonicalFile
            .takeIf { it.path.startsWith(root.path + File.separator) && it.isFile }
    }
    else -> (origin as MarkdownOrigin.Remote).let {
        resolveRemote("https://raw.githubusercontent.com/${it.owner}/${it.repo}/${it.ref}/", it.filePath, src)
    }
}

@Composable
fun MarkdownPreview(source: String, origin: MarkdownOrigin, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val baseColor = MaterialTheme.colorScheme.onSurface
    val palette = rememberSyntaxPalette(baseColor)
    // Badges are SVG, which Coil only decodes with the extra decoder.
    val loader = remember(context) {
        ImageLoader.Builder(context).components { add(SvgDecoder.Factory()) }.build()
    }
    val host = MarkdownHost(
        image = { src, alt, onClick ->
            var failed by remember(src) { mutableStateOf(false) }
            val model = remember(src, origin) { imageModel(origin, src) }
            val click = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            if (model == null || failed) {
                Text("[${alt.ifBlank { "image" }}]", click, style = MaterialTheme.typography.bodySmall)
            } else {
                AsyncImage(
                    model = model,
                    imageLoader = loader,
                    contentDescription = alt,
                    contentScale = ContentScale.Inside,
                    onError = { failed = true },
                    modifier = click.heightIn(max = 320.dp)
                )
            }
        },
        highlight = { code, language ->
            SyntaxHighlight.highlight(code, SyntaxHighlight.languageFromPath("x.$language"), palette)
        },
        openLink = { link ->
            val url = when {
                hasScheme(link) -> link.takeIf { it.startsWith("http") || it.startsWith("mailto:") }
                // In-page anchors are not supported.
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
