package app.kaze

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler

/** The StillCraft bot and site: deep links file a bug or an idea for Kaze or follow its releases. */
private const val BOT = "https://t.me/ArcaneWhisperBot?start="
private const val SLUG = "kaze"

private val links = listOf(
    "Сообщить об ошибке" to "${BOT}bug_$SLUG",
    "Предложить идею" to "${BOT}wish_$SLUG",
    "Следить за обновлениями" to "${BOT}f_$SLUG",
    "Чат StillCraft в Telegram" to "https://t.me/+Q4gFEDk8O842OGVi",
    "Поддержать проект" to "https://bigdevwhale.github.io/stillcraft/support/",
)

@Composable
fun CommunitySettings() {
    val uri = LocalUriHandler.current
    Label("Сообщество", cream, 16)
    links.forEach { (title, url) ->
        TextButton(onClick = { runCatching { uri.openUri(url) } }) { Text(title) }
    }
    Label("Ссылки открываются в Telegram или браузере, только когда вы на них нажмёте.")
}
