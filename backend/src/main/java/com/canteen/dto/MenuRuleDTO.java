package com.canteen.dto;

import lombok.Data;

import java.util.List;

/**
 * 生成规则保存请求：完整覆盖餐次 × 类别 的数量
 */
@Data
public class MenuRuleDTO {

    private List<RuleItem> rules;

    @Data
    public static class RuleItem {
        private String mealType;
        private String category;
        private Integer quantity;
    }
}
