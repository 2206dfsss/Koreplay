package com.github.tvbox.osc.mobile.ext.audio

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.rounded.Headphones
import com.github.tvbox.osc.mobile.ext.audio.data.AudioPlayback
import com.github.tvbox.osc.mobile.ext.audio.data.AudioRepository
import com.github.tvbox.osc.mobile.ext.audio.data.AudioStore
import com.github.tvbox.osc.mobile.ext.audio.ui.AudioFloatBar
import com.github.tvbox.osc.mobile.ext.audio.ui.AudioTabScreen
import com.github.tvbox.osc.mobile.extension.DownloadWorker
import com.github.tvbox.osc.mobile.extension.ExtensionRegistry
import com.github.tvbox.osc.mobile.extension.MobileExtension
import com.github.tvbox.osc.mobile.extension.NavTab
import com.github.tvbox.osc.mobile.extension.RootOverlay
import com.github.tvbox.osc.mobile.reading.data.ReadingDownload

/**
 * 听书扩展入口。类名固定为 `com.github.tvbox.osc.mobile.ext.<插件 id>.PluginEntry`，无参构造。
 *
 * 只登记底部导航的「听书」tab：
 * 听书源就是「设置 → 接口配置」里带 `[听]` 标记的站点，换源在听书首页左上角点源名。
 * 播放器占整屏时通过 [NavTab.hideNavigation] 让宿主收起底部导航。
 */
class PluginEntry : MobileExtension {

    override fun register(registry: ExtensionRegistry) {
        registry.navTab(
            NavTab(
                id = "audio.main",
                label = "听书",
                icon = Icons.Outlined.Headphones,
                activeIcon = Icons.Rounded.Headphones,
                order = 55,
                hideNavigation = { AudioFullscreen.active },
            ) { bottomPadding ->
                AudioTabScreen(bottomPadding = bottomPadding)
            },
        )
        // 听书悬浮播放条：挂到宿主的根层，切 tab 也不消失；点它跳回听书 tab
        registry.rootOverlay(
            RootOverlay { ctx ->
                AudioFloatBar(
                    navInset = ctx.navInset,
                    hidden = ctx.hidden,
                    onOpen = {
                        AudioPlayback.openRequest = true
                        ctx.openTab("audio.main")
                    },
                )
            },
        )
        // 下载中心下听书：本模块自己解析音轨并落盘
        registry.downloadWorker(
            DownloadWorker("audio") { context, sourceKey, bookName, chapterName, chapterId ->
                val source = AudioStore.sources().firstOrNull { it.key == sourceKey }
                    ?: throw IllegalStateException("找不到听书源")
                val track = AudioRepository.track(source, chapterId)
                ReadingDownload.saveAudioChapter(context, bookName, chapterName, track.url)
            },
        )
    }
}
