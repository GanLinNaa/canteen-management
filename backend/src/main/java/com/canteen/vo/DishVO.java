package com.canteen.vo;

import com.canteen.entity.Dish;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 菜品详情 VO（含配方明细）
 */
@Data
public class DishVO {

    private Long id;

    private String name;

    private String category;

    private BigDecimal price;

    private String remark;

    private Integer status;

    private List<MaterialVO> materials;

    @Data
    public static class MaterialVO {
        private Long id;
        private String materialName;
        private BigDecimal quantity;
        private String unit;
        private BigDecimal unitPrice;
        private BigDecimal amount;
    }

    public static DishVO from(Dish dish, List<MaterialVO> materials) {
        DishVO vo = new DishVO();
        vo.setId(dish.getId());
        vo.setName(dish.getName());
        vo.setCategory(dish.getCategory());
        vo.setPrice(dish.getPrice());
        vo.setRemark(dish.getRemark());
        vo.setStatus(dish.getStatus());
        vo.setMaterials(materials);
        return vo;
    }
}
