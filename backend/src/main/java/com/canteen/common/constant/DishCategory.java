package com.canteen.common.constant;

/**
 * 菜品类别字典枚举。
 * 类别、单位、餐次均以字典/枚举形式维护，便于后续扩展。
 */
public enum DishCategory {

    MEAT("荤", "meat"),
    HALF_MEAT("半荤", "half_meat"),
    VEGETABLE("素", "vegetable"),
    SOUP("汤", "soup");

    /** 中文名称 */
    private final String label;

    /** 英文标识（用于前端 value 与内部存储） */
    private final String code;

    DishCategory(String label, String code) {
        this.label = label;
        this.code = code;
    }

    public String getLabel() {
        return label;
    }

    public String getCode() {
        return code;
    }

    /**
     * 根据中文标签查找枚举
     */
    public static DishCategory fromLabel(String label) {
        for (DishCategory c : values()) {
            if (c.label.equals(label)) {
                return c;
            }
        }
        return null;
    }

    public static DishCategory fromCode(String code) {
        for (DishCategory c : values()) {
            if (c.code.equals(code)) {
                return c;
            }
        }
        return null;
    }
}
