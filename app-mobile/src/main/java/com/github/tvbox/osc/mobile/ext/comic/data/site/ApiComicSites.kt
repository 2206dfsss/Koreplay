package com.github.tvbox.osc.mobile.ext.comic.data.site

import com.github.tvbox.osc.api.ApiConfig
import com.github.tvbox.osc.bean.SourceBean
import com.github.tvbox.osc.mobile.ext.comic.data.ComicSource
import com.github.tvbox.osc.util.HawkConfig
import com.orhanobut.hawk.Hawk

/**
 * 漫画源 = 「接口配置」里站名带 `[画]` 标记的站源（`[漫]` 是动漫、`[书]` 是小说，都不收）。
 *
 * 不再单独维护一套漫画接口配置：App 拉取的接口配置已经把站点都解析进 [ApiConfig]，
 * 这里只做筛选与地址归一化，然后在 [TvBoxApiSite] 里按 drpy 的五个接口取数据。
 *
 * 两个必要的归一化：
 * - 回环地址：接口配置里的站点常写成 `http://127.0.0.1:7788/...`（服务器自己视角），
 *   手机上是手机自己，统一换成配置地址的主机（如 `192.168.1.5`）。
 * - 非 JSON 站源：`do=php` 的 PHP 采集站、`csp_`/`jar` 之类走 Spider 的站点拿不到 JSON，直接跳过。
 */
object ApiComicSites {

    /**
     * 站名里带这些标记的就是漫画源。
     * 只有 `[画]` 类算漫画；`[漫]` 是动漫（番剧视频），`[书]` 是小说，都不收。
     */
    private val MARKERS = listOf("[画]", "[畫]", "[漫画]")

    /** 番剧/动漫是视频站，别混进漫画 tab */
    private val VIDEO_WORDS = listOf("动漫", "動漫", "番剧", "番劇")

    /** 当前接口配置里可用的漫画源，按配置顺序 */
    fun all(): List<ComicSource> {
        val configUrl = runCatching { Hawk.get<String>(HawkConfig.API_URL, "") ?: "" }.getOrDefault("")
        val sites = runCatching { ApiConfig.get().getSourceBeanList() ?: emptyList() }.getOrDefault(emptyList())
        return sites.asSequence()
            .filter { isComic(it) }
            .mapNotNull { bean ->
                val name = bean.name.ifBlank { bean.key }
                val api = normalize(bean.api, configUrl)
                if (api.isBlank()) null
                else ComicSource(
                    key = bean.key.ifBlank { name },
                    name = name,
                    api = api,
                    header = emptyMap(),
                    ext = TvBoxApiSite.EXT,
                )
            }
            .distinctBy { it.api }
            .toList()
    }

    /** 站名带漫画标记、且地址是 http 接口的站源才算 */
    fun isComic(bean: SourceBean): Boolean {
        val name = bean.name.ifBlank { bean.key }
        if (name.isBlank()) return false
        if (VIDEO_WORDS.any { name.contains(it) }) return false
        if (MARKERS.none { name.contains(it) }) return false
        val api = bean.api.trim()
        if (!api.startsWith("http://") && !api.startsWith("https://")) return false
        // /cat/*.js、csp_ / jar 这类本地脚本只有 App 自己能执行，当接口取不到 JSON
        if (!api.contains("/api/")) return false
        if (api.contains("do=php")) return false
        return true
    }

    /** 补全相对地址、换掉回环主机 */
    private fun normalize(raw: String, configUrl: String): String {
        val api = raw.trim().ifBlank { return "" }
        val absolute = when {
            api.startsWith("http://") || api.startsWith("https://") -> api
            api.startsWith("//") -> "https:$api"
            api.startsWith("/") -> originOf(configUrl) + api
            else -> return ""
        }
        return rewriteLoopback(absolute, configUrl)
    }

    /** 配置里写 127.0.0.1 时，换成配置地址所在主机 */
    private fun rewriteLoopback(api: String, configUrl: String): String {
        val host = originOf(api)
        if (host.isBlank()) return api
        val loopback = host.contains("127.0.0.1") || host.contains("localhost") || host.contains("[::1]")
        if (!loopback) return api
        val target = originOf(configUrl)
        if (target.isBlank() || target == host) return api
        return target + api.removePrefix(host)
    }

    /** scheme://host:port，去掉 `user:pass@` 这段（配置地址可能带 Basic 认证信息） */
    private fun originOf(url: String): String {
        if (url.isBlank() || !url.contains("://")) return ""
        val scheme = url.substringBefore("://")
        val authority = url.substringAfter("://").substringBefore('/')
        val host = authority.substringAfterLast('@')
        if (host.isBlank()) return ""
        return "$scheme://$host"
    }
}
