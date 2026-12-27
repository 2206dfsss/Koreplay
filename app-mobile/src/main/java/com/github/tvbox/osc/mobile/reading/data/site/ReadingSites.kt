package com.github.tvbox.osc.mobile.reading.data.site

import com.github.tvbox.osc.api.ApiConfig
import com.github.tvbox.osc.bean.SourceBean
import com.github.tvbox.osc.mobile.reading.data.ReadingSource
import com.github.tvbox.osc.util.HawkConfig
import com.orhanobut.hawk.Hawk

/**
 * 阅读类站源的统一筛选：从「设置 → 接口配置」已经解析好的站点里，按站名标记挑出目标类型。
 *
 * - 漫画 `[画]`、小说 `[书]`、听书 `[听]` 各自传自己的标记；
 * - `[漫]` 是动漫（番剧视频）、`[书]` 之于漫画等互不干扰，由调用方决定收哪些标记；
 * - 只收能直接返回 JSON 的 `/api/…` 站源；`/cat/` 下的单文件 JS、`do=php`、`csp_`、`jar` 都拿不到 JSON；
 * - 配置里写 `127.0.0.1` 的站点，自动换成「接口配置地址」的主机，手机才连得上。
 */
object ReadingSites {

    private val VIDEO_WORDS = listOf("动漫", "動漫", "番剧", "番劇")

    /** 接口配置解析 + 站点筛选不便宜：按「配置地址 + 站点数 + 标记」缓存，切换 tab / 重组时不再重复算 */
    private val cache = HashMap<String, List<ReadingSource>>()

    fun all(markers: List<String>): List<ReadingSource> {
        val configUrl = runCatching { Hawk.get<String>(HawkConfig.API_URL, "") ?: "" }.getOrDefault("")
        val sites = runCatching { ApiConfig.get().getSourceBeanList() ?: emptyList() }.getOrDefault(emptyList())
        val cacheKey = configUrl + "#" + System.identityHashCode(sites) + "#" + markers.joinToString(",")
        synchronized(cache) { cache[cacheKey] }?.let { return it }
        val built = sites.asSequence()
            .filter { isTarget(it, markers) }
            .mapNotNull { bean ->
                val name = bean.name.ifBlank { bean.key }
                val api = normalize(bean.api, configUrl)
                if (api.isBlank()) {
                    null
                } else {
                    ReadingSource(key = bean.key.ifBlank { name }, name = name, api = api)
                }
            }
            .distinctBy { it.api }
            .toList()
        synchronized(cache) {
            if (cache.size > 8) cache.clear()
            cache[cacheKey] = built
        }
        return built
    }

    fun isTarget(bean: SourceBean, markers: List<String>): Boolean {
        val name = bean.name.ifBlank { bean.key }
        if (name.isBlank()) return false
        if (VIDEO_WORDS.any { name.contains(it) }) return false
        if (markers.none { name.contains(it) }) return false
        val api = bean.api.trim()
        if (!api.startsWith("http://") && !api.startsWith("https://")) return false
        if (!api.contains("/api/")) return false
        if (api.contains("do=php")) return false
        return true
    }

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

    private fun rewriteLoopback(api: String, configUrl: String): String {
        val host = originOf(api)
        if (host.isBlank()) return api
        val loopback = host.contains("127.0.0.1") || host.contains("localhost") || host.contains("[::1]")
        if (!loopback) return api
        val target = originOf(configUrl)
        if (target.isBlank() || target == host) return api
        return target + api.removePrefix(host)
    }

    private fun originOf(url: String): String {
        if (url.isBlank() || !url.contains("://")) return ""
        val scheme = url.substringBefore("://")
        val authority = url.substringAfter("://").substringBefore('/')
        val host = authority.substringAfterLast('@')
        if (host.isBlank()) return ""
        return "$scheme://$host"
    }
}
