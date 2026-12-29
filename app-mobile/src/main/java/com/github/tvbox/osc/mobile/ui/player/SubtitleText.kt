package com.github.tvbox.osc.mobile.ui.player

/** 字幕模型里的文本可能带 ASS 换行、HTML 换行或标签，音乐页自绘歌词前统一转成纯文本。 */
internal fun plainSubtitleText(raw: String?): String = raw.orEmpty()
    .replace("\\N", "\n")
    .replace("<br />", "\n")
    .replace(Regex("<[^>]+>"), "")
    .trim()
