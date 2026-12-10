package ai.opendesign.android.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.opendesign.android.R

/**
 * Exact desktop icons: upstream renders Remix Icon glyphs
 * (apps/web/src/components/Icon.tsx maps names to remixicon@4.9.1).
 * The same remixicon.ttf from upstream public/ is bundled here, so every
 * glyph is pixel-identical to desktop — no Material substitutes.
 */
val RemixIconFont = FontFamily(Font(R.font.remix_icon))

/** Remix glyph codepoints (from upstream styles/remixicon/remixicon.css). */
object OdGlyph {
    const val HOME = "\uEE1F" // home-5-line
    const val HOME_FILL = "\uEE1E" // home-5-fill
    const val GLOBE = "\uEDCF" // global-line
    const val FOLDER = "\uED6A" // folder-line
    const val FOLDER_OPEN = "\uED70" // folder-open-line
    const val PALETTE = "\uEFC5" // palette-line
    const val PUZZLE = "\uF451" // puzzle-line
    const val SETTINGS = "\uF0E6" // settings-3-line
    const val SEARCH = "\uF0D1" // search-line
    const val PLUS = "\uEA13" // add-line
    const val ARROW_UP = "\uEA76" // arrow-up-line
    const val ARROW_LEFT = "\uEA60" // arrow-left-line
    const val ARROW_RIGHT = "\uEA6C" // arrow-right-line
    const val CHEVRON_DOWN = "\uEA4E" // arrow-down-s-line
    const val CHEVRON_RIGHT = "\uEA6E" // arrow-right-s-line
    const val CHEVRON_LEFT = "\uEA64" // arrow-left-s-line
    const val EYE = "\uECB5" // eye-line
    const val CODE = "\uEBA9" // code-line
    const val COMPUTER = "\uEBCA" // computer-line
    const val TABLET = "\uF1E0" // tablet-line
    const val SMARTPHONE = "\uF15A" // smartphone-line
    const val SHARE = "\uF0FD" // share-forward-line
    const val DOWNLOAD = "\uEC54" // download-2-line
    const val SPARKLING = "\uF36D" // sparkling-line
    const val MAGIC = "\uEEEA" // magic-line
    const val GRID = "\uEE90" // layout-grid-line
    const val LAYOUT = "\uEE95" // layout-line
    const val FILE = "\uECEB" // file-line
    const val FILE_TEXT = "\uED0F" // file-text-line
    const val FILE_CODE = "\uECD1" // file-code-line
    const val CHAT = "\uEB4D" // chat-1-line
    const val MORE = "\uEF77" // more-2-line
    const val MORE_H = "\uEF79" // more-line
    const val CLOSE = "\uEB99" // close-line
    const val CHECK = "\uEB7B" // check-line
    const val REFRESH = "\uF064" // refresh-line
    const val HISTORY = "\uEE17" // history-line
    const val SLIDES = "\uF158" // slideshow-line
    const val VIDEO = "\uF282" // video-line
    const val IMAGE = "\uEE4B" // image-line
    const val BRUSH = "\uEB01" // brush-line
    const val STACK = "\uF181" // stack-line
    const val APPS = "\uEA44" // apps-line
    const val DASHBOARD = "\uEC14" // dashboard-line
    const val ATTACH = "\uEA84" // attachment-2
    const val EDIT = "\uEC86" // edit-line
    const val EXTERNAL = "\uECAF" // external-link-line
    const val COPY = "\uECD5" // file-copy-line
    const val THUMB_UP = "\uF207" // thumb-up-line
    const val THUMB_DOWN = "\uF205" // thumb-down-line
    const val STOP = "\uF1A0" // stop-fill
    const val SEND = "\uF0D8" // send-plane-2-line
    const val ARTBOARD = "\uEA7A" // artboard-2-line
    const val KANBAN = "\uF44A" // kanban-view
    const val TEAM = "\uF1EE" // team-line
    const val USER = "\uF264" // user-line
    const val BELL = "\uEF94" // notification-3-line
    const val PANEL_LEFT = "\uEE94" // layout-left-line
    const val SLIDERS = "\uEC9D" // equalizer-line
    const val BOOK = "\uEADB" // book-open-line
    const val MUSIC = "\uEF83" // music-2-line
    const val MIC = "\uEF50" // mic-line
    const val CAMERA = "\uEB31" // camera-line
    const val COMMENT = "\uEC3A" // discuss-line
    const val DELETE = "\uEC2A" // delete-bin-line
    const val IMPORT = "\uF24A" // upload-2-line
    const val FOLDER_2 = "\uED52" // folder-2-line
    const val KEYNOTE = "\uEE77" // keynote-line
    const val VIDEO_AI = "\uF5A2" // video-ai-line
    const val PLANET = "\uF39E" // planet-line
    const val BAR_CHART = "\uEA98" // bar-chart-box-line
    const val SPARKLING_FILL = "\uF36A" // sparkling-2-fill
    const val ARROW_UP_FILL = "\uEA75" // arrow-up-fill
    const val BRAIN = "\uF2F7" // brain-line
    const val LIGHTBULB = "\uEEA9" // lightbulb-line
    const val SHIELD = "\uF108" // shield-line
    const val INFO = "\uEE59" // information-line
    const val REPEAT = "\uF074" // repeat-line
    const val PLUG = "\uF019" // plug-line
}

@Composable
fun OdIcon(
    glyph: String,
    contentDescription: String?,
    tint: Color,
    size: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    Text(
        text = glyph,
        color = tint,
        fontSize = size.value.sp,
        lineHeight = size.value.sp,
        fontFamily = RemixIconFont,
        modifier = modifier,
    )
}

/** Load a bundled asset image (upstream thumbnails / logo mark). */
@Composable
fun rememberAssetBitmap(path: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(path) {
        runCatching {
            context.assets.open(path).use { input ->
                BitmapFactory.decodeStream(input)?.asImageBitmap()
            }
        }.getOrNull()
    }
}

@Composable
fun AssetImage(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    tint: Color? = null,
) {
    val bitmap = rememberAssetBitmap(path)
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            colorFilter = tint?.let { ColorFilter.tint(it) },
        )
    }
}
