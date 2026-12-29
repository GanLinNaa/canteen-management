package com.canteen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.canteen.entity.Dish;
import org.apache.ibatis.annotations.Mapper;

/**
 * 菜品 Mapper
 */
@Mapper
public interface DishMapper extends BaseMapper<Dish> {
}
