package com.screenpilot.ai

object CommandParser { fun parse(raw: String): String? { val s=raw.trim().lowercase(); return if(s.matches(Regex("(tap|click) id [a-h] ?0?[1-8]"))) s else null } }
