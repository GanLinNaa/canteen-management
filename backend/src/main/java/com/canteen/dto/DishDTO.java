package com.canteen.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 菜品新增/编辑请求（含配方明细）
 */
@Data
public class DishDTO {

    private Long id;

    @NotBlank(message = "菜品名称不能为空")
    private String name;

    @NotBlank(message = "菜品类别不能为空")
    private String category;

    private String remark;

    @NotNull(message = "状态不能为空")
    private Integer status;

    /** 配方明细列表 */
    @Valid
    @NotEmpty(message = "配方明细不能为空")
    private List<MaterialDTO> materials;

    /**
     * 配方明细项
     */
    @Data
    public static class MaterialDTO {

        private Long id;

        @NotBlank(message = "材料名称不能为空")
        private String materialName;

        @NotNull(message = "用量不能为空")
        @DecimalMin(value = "0.001", message = "用量必须大于 0")
        private java.math.BigDecimal quantity;

        @NotBlank(message = "单位不能为空")
        private String unit;

        @NotNull(message = "单位价格不能为空")
        @DecimalMin(value = "0", message = "单位价格不能为负数")
        private java.math.BigDecimal unitPrice;
    }
}
