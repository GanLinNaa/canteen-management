package com.canteen.common.constant;

/**
 * 周食谱状态字典
 */
public enum WeekMenuStatus {

    DRAFT("draft", "草稿"),
    PUBLISHED("published", "已发布");

    private final String code;
    private final String label;

    WeekMenuStatus(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }
}
