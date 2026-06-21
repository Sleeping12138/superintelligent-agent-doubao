package cn.llm.mentor.agent.utils;

import java.util.ArrayList;
import java.util.List;

/**
 * &lt;think/&gt; 标签解析器。
 *
 * @author zjy
 */
public final class ThinkTagParser {

    private static final String THINK_START = "<think";
    private static final String THINK_END = "</think";

    private ThinkTagParser() {
    }

    /**
     * 内容段，标识是思考内容还是正常文本。
     */
    public record Segment(boolean thinking, String content) {
    }

    /**
     * 解析结果。
     */
    public record ParseResult(List<Segment> segments, boolean inThink) {
    }

    /**
     * 非流式去除思考标签
     * 去除文本中的 &lt;think...&gt;...&lt;/think/&gt; 标签及其内容。
     */
    public static String stripThinkTags(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        String endTag = "</think/>";
        int lastIndex = input.lastIndexOf(endTag);
        String result;
        if (lastIndex != -1) {
            // 有</think/>，获取think之后的文本
            result = input.substring(lastIndex + endTag.length()).trim();
        } else {
            // 没有</think/>
            result = input;
        }

        // 将获取的文本中移除所有可能存在的<think>标签
        result = result.replaceAll("(?s)<think.*?</think/>", "").trim();
        return result;
    }


    /**
     * 流式拆分think内容
     */
    public static ParseResult parse(String chunk, boolean inThink) {
        if (chunk == null || chunk.isEmpty()) {
            return new ParseResult(List.of(), inThink);
        }

        // 由于输入的chunk可能包含多个<think>标签
        List<Segment> segments = new ArrayList<>();
        boolean currentInThink = inThink;
        int index = 0;

        while (index < chunk.length()) {
            int thinkStartIdx = chunk.indexOf(THINK_START, index);
            int thinkEndIdx = chunk.indexOf(THINK_END, index);

            int nextTagPos;
            boolean isStartTag;

            if (thinkStartIdx == -1 && thinkEndIdx == -1) {
                String remaining = chunk.substring(index);
                if (!remaining.isEmpty()) {
                    segments.add(new Segment(currentInThink, remaining));
                }
                break;
            }

            if (thinkStartIdx != -1 && (thinkEndIdx == -1 || thinkStartIdx < thinkEndIdx)) {
                nextTagPos = thinkStartIdx;
                isStartTag = true;
            } else {
                nextTagPos = thinkEndIdx;
                isStartTag = false;
            }

            if (nextTagPos > index) {
                String beforeTag = chunk.substring(index, nextTagPos);
                if (!beforeTag.isEmpty()) {
                    segments.add(new Segment(currentInThink, beforeTag));
                }
            }

            int tagEnd = chunk.indexOf('>', nextTagPos);
            if (tagEnd == -1) {
                currentInThink = isStartTag;
                break;
            }

            currentInThink = isStartTag;
            index = tagEnd + 1;
        }

        return new ParseResult(segments, currentInThink);
    }
}
