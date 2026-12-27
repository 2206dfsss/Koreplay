package com.github.tvbox.osc.mobile.ext.novel

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.MenuBook
import com.github.tvbox.osc.mobile.ext.novel.data.NovelRepository
import com.github.tvbox.osc.mobile.ext.novel.data.NovelStore
import com.github.tvbox.osc.mobile.ext.novel.ui.NovelTabScreen
import com.github.tvbox.osc.mobile.extension.DownloadWorker
import com.github.tvbox.osc.mobile.extension.ExtensionRegistry
import com.github.tvbox.osc.mobile.extension.MobileExtension
import com.github.tvbox.osc.mobile.extension.NavTab
import com.github.tvbox.osc.mobile.reading.data.ReadingDownload

/**
 * 小说扩展入口。类名固定为 `com.github.tvbox.osc.mobile.ext.<插件 id>.PluginEntry`，无参构造。
 *
 * 只登记底部导航的「小说」tab：
 * 小说源就是「设置 → 接口配置」里带 `[书]` 标记的站点，换源在小说首页左上角点源名。
 * 阅读器占整屏时通过 [NavTab.hideNavigation] 让宿主收起底部导航。
 */
class PluginEntry : MobileExtension {

    override fun register(registry: ExtensionRegistry) {
        registry.navTab(
            NavTab(
                id = "novel.main",
                label = "小说",
                icon = Icons.Outlined.MenuBook,
                activeIcon = Icons.Rounded.MenuBook,
                order = 45,
                hideNavigation = { NovelFullscreen.active },
            ) { bottomPadding ->
                NovelTabScreen(bottomPadding = bottomPadding)
            },
        )
        // 下载中心下小说：本体按 kind 分派到这里，本模块自己取正文并落盘
        registry.downloadWorker(
            DownloadWorker("novel") { context, sourceKey, bookName, chapterName, chapterId ->
                val source = NovelStore.sources().firstOrNull { it.key == sourceKey }
                    ?: throw IllegalStateException("找不到小说源")
                val content = NovelRepository.chapter(source, chapterId)
                if (content.text.isBlank()) throw IllegalStateException("正文为空")
                ReadingDownload.saveNovelChapter(
                    context = context,
                    bookName = bookName,
                    chapterName = chapterName,
                    title = content.title.ifBlank { chapterName },
                    text = content.text,
                )
            },
        )
    }
}
