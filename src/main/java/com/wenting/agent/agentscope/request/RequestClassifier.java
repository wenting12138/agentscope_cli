package com.wenting.agent.agentscope.request;

import java.util.Locale;

public final class RequestClassifier {

    private RequestClassifier() {
    }

    public static RequestType classify(String input) {
        if (input == null || input.isBlank()) {
            return RequestType.GENERAL;
        }

        String normalized = input.toLowerCase(Locale.ROOT);
        if (containsAny(normalized,
                "snippet",
                "example only",
                "just show code",
                "don't write files",
                "do not write files",
                "no file changes",
                "不要写文件",
                "不用写文件",
                "只给代码",
                "只看代码",
                "代码片段",
                "示例代码",
                "解释",
                "说明",
                "analyze",
                "explain")) {
            return RequestType.READ_ONLY_EXPLANATION;
        }

        if (containsAny(normalized,
                "写一个网页",
                "写个网页",
                "做一个网页",
                "html",
                "index.html",
                "五子棋",
                "贪吃蛇",
                "俄罗斯方块",
                "生成页面",
                "创建页面",
                "写一个页面",
                "写个页面",
                "创建文件",
                "写入文件",
                "保存到文件",
                "生成文件",
                "脚本",
                "项目改动",
                "修改项目",
                "实现功能",
                "创建应用",
                "demo",
                "app",
                "web page",
                "html page",
                "create a file",
                "write to file",
                "build a page",
                "build a demo",
                "build a game",
                "create an app",
                "create a webpage",
                "implement")) {
            return RequestType.WORKSPACE_CHANGE;
        }

        return RequestType.GENERAL;
    }

    private static boolean containsAny(String input, String... keywords) {
        for (String keyword : keywords) {
            if (input.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
