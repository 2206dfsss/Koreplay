package com.github.tvbox.osc.mobile.ext.comic

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.Image
import com.github.tvbox.osc.mobile.ext.comic.data.ComicRepository
import com.github.tvbox.osc.mobile.ext.comic.data.ComicStore
import com.github.tvbox.osc.mobile.ext.comic.ui.ComicTabScreen
import com.github.tvbox.osc.mobile.extension.DownloadWorker
import com.github.tvbox.osc.mobile.extension.ExtensionRegistry
import com.github.tvbox.osc.mobile.extension.MobileExtension
import com.github.tvbox.osc.mobile.extension.NavTab
import com.github.tvbox.osc.mobile.reading.data.ReadingDownload

/**
 * 漫画扩展入口。类名固定为 `com.github.tvbox.osc.mobile.ext.<插件 id>.PluginEntry`，无参构造。
 *
 * 只登记底部导航的「漫画」tab：
 * 漫画源就是「设置 → 接口配置」里带 `[画]` 标记的站点，源的选择在漫画首页左上角的弹层里，
 * 不再单独做源管理页和设置入口。阅读器占整屏时通过 [NavTab.hideNavigation] 让宿主收起底部导航。
 */
class PluginEntry : MobileExtension {

    override fun register(registry: ExtensionRegistry) {
        registry.navTab(
            NavTab(
                id = "comic.main",
                label = "漫画",
                icon = Icons.Outlined.Image,
                activeIcon = Icons.Rounded.Image,
                order = 50,
                hideNavigation = { ComicFullscreen.active },
            ) { bottomPadding ->
                ComicTabScreen(bottomPadding = bottomPadding)
            },
        )
        // 下载中心下漫画：本模块自己取图片并落盘
        registry.downloadWorker(
            DownloadWorker("comic") { context, sourceKey, bookName, chapterName, chapterId ->
                val source = ComicStore.sources().firstOrNull { it.key == sourceKey }
                    ?: throw IllegalStateException("找不到漫画源")
                val pages = ComicRepository.chapterPages(source, chapterId)
                if (pages.isEmpty()) throw IllegalStateException("这一话没有图片")
                ReadingDownload.saveComicChapter(context, bookName, chapterName, pages)
            },
        )
    }
}
