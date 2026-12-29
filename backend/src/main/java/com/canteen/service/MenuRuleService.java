package com.canteen.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canteen.dto.MenuRuleDTO;
import com.canteen.entity.MenuRule;
import com.canteen.mapper.MenuRuleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 生成规则服务
 */
@Service
public class MenuRuleService {

    private final MenuRuleMapper menuRuleMapper;

    public MenuRuleService(MenuRuleMapper menuRuleMapper) {
        this.menuRuleMapper = menuRuleMapper;
    }

    /**
     * 查询全部规则
     */
    public List<MenuRule> list() {
        return menuRuleMapper.selectList(new LambdaQueryWrapper<MenuRule>().orderByAsc(MenuRule::getMealType));
    }

    /**
     * 保存规则（整体覆盖）
     */
    @Transactional(rollbackFor = Exception.class)
    public void save(MenuRuleDTO dto) {
        menuRuleMapper.delete(new LambdaQueryWrapper<MenuRule>().ne(MenuRule::getId, 0L));
        if (dto.getRules() == null) {
            return;
        }
        for (MenuRuleDTO.RuleItem item : dto.getRules()) {
            MenuRule rule = new MenuRule();
            rule.setMealType(item.getMealType());
            rule.setCategory(item.getCategory());
            rule.setQuantity(item.getQuantity() == null ? 0 : item.getQuantity());
            menuRuleMapper.insert(rule);
        }
    }
}
