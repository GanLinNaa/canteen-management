package com.canteen.common.constant;

/**
 * 餐次字典枚举
 */
public enum MealType {

    BREAKFAST("早", "breakfast"),
    LUNCH("中", "lunch"),
    DINNER("晚", "dinner");

    private final String label;
    private final String code;

    MealType(String label, String code) {
        this.label = label;
        this.code = code;
    }

    public String getLabel() {
        return label;
    }

    public String getCode() {
        return code;
    }

    public static MealType fromLabel(String label) {
        for (MealType m : values()) {
            if (m.label.equals(label)) {
                return m;
            }
        }
        return null;
    }

    public static MealType fromCode(String code) {
        for (MealType m : values()) {
            if (m.code.equals(code)) {
                return m;
            }
        }
        return null;
    }
}
