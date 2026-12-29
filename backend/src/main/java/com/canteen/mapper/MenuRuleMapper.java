package com.canteen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.canteen.entity.MenuRule;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;

/**
 * 生成规则 Mapper
 */
@Mapper
public interface MenuRuleMapper extends BaseMapper<MenuRule> {

    /**
     * 物理删除全部规则（保存规则采用「整体覆盖」语义，需真正删除旧行，
     * 否则逻辑删除的旧行仍占用唯一索引 uk_meal_category 导致重新插入冲突）
     */
    @Delete("DELETE FROM menu_rule")
    int deleteAllPhysical();
}
