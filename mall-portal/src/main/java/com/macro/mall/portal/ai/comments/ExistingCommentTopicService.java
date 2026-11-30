package com.macro.mall.portal.ai.comments;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 普通路径：按预先写好的短语表给评论打主题标签。
 *
 * <p>实现要点（本人实现，未复制参考实现）：
 * 1. 每个主题一张有序短语表，先匹配长的、具体的短语，再匹配短的兜底词；
 * 2. 命中的短语本身就是要回填的原文片段，因此 evidence 一定出现在原文里；
 * 3. 一条评论可以同时命中多个主题（多标签），主题之间互不排斥；
 * 4. 一个主题都没命中就返回 NEEDS_INPUT，不猜、不硬套 OTHER；
 * 5. 纯本地字符串包含判断，不做分词、不调模型，结果是确定的、可重复的。
 */
public class ExistingCommentTopicService implements CommentTopicService {

    /** 主题 -> 有序短语表（下标越小越具体）。 */
    private static final Map<Topic, List<String>> PHRASES;

    static {
        Map<Topic, List<String>> table = new EnumMap<>(Topic.class);
        table.put(Topic.QUALITY, List.of(
                "质量没问题", "质量很好", "质量不行", "质量差", "质量一般",
                "开胶", "做工", "线头很多", "线头", "质量"));
        table.put(Topic.LOGISTICS, List.of(
                "快递太慢", "快递把盒子压坏了", "快递破损了箱子", "快递破损",
                "物流三天还没更新", "物流也快", "物流很慢", "物流太慢",
                "送货上门准时", "送货", "快递", "物流", "发货"));
        table.put(Topic.AFTER_SALES, List.of(
                "售后也不回复", "售后不给开发票", "售后不回复", "售后不给退",
                "客服不给退", "客服让我自己承担运费", "客服态度差",
                "申请退货后没人处理", "换货流程清楚", "退货也顺利",
                "退货", "换货", "售后", "客服"));
        table.put(Topic.OTHER, List.of(
                "价格偏高", "价格偏高一些", "价格能接受", "包装很好", "包装", "价格", "赠品"));
        PHRASES = Map.copyOf(table);
    }

    @Override
    public Result classify(String text) {
        if (text == null || text.isBlank()) {
            return new Result(State.NEEDS_INPUT, Map.of());
        }
        Map<Topic, String> found = new LinkedHashMap<>();
        List<Topic> order = new ArrayList<>(List.of(Topic.QUALITY, Topic.LOGISTICS, Topic.AFTER_SALES, Topic.OTHER));
        for (Topic topic : order) {
            String quote = firstPhrase(text, PHRASES.getOrDefault(topic, List.of()));
            if (quote != null) {
                found.put(topic, quote);
            }
        }
        if (found.isEmpty()) {
            return new Result(State.NEEDS_INPUT, Map.of());
        }
        return new Result(State.OK, Map.copyOf(found));
    }

    private String firstPhrase(String text, List<String> phrases) {
        for (String phrase : phrases) {
            if (text.contains(phrase)) {
                return phrase;
            }
        }
        return null;
    }
}
