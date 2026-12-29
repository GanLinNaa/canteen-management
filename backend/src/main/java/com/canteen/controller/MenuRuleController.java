package com.canteen.controller;

import com.canteen.common.constant.DishCategory;
import com.canteen.common.constant.MealType;
import com.canteen.common.result.Result;
import com.canteen.dto.MenuRuleDTO;
import com.canteen.entity.MenuRule;
import com.canteen.service.MenuRuleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 生成规则接口
 */
@RestController
@RequestMapping("/api/rule")
public class MenuRuleController {

    private final MenuRuleService menuRuleService;

    public MenuRuleController(MenuRuleService menuRuleService) {
        this.menuRuleService = menuRuleService;
    }

    @GetMapping("/list")
    public Result<List<MenuRule>> list() {
        return Result.success(menuRuleService.list());
    }

    @PostMapping("/save")
    public Result<Void> save(@RequestBody MenuRuleDTO dto) {
        menuRuleService.save(dto);
        return Result.success("保存成功", null);
    }

    /**
     * 返回字典：餐次 + 类别，供前端渲染表格
     */
    @GetMapping("/dict")
    public Result<Map<String, List<Map<String, String>>>> dict() {
        Map<String, List<Map<String, String>>> result = new LinkedHashMap<>();

        List<Map<String, String>> meals = new ArrayList<>();
        for (MealType m : MealType.values()) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("code", m.getCode());
            item.put("label", m.getLabel());
            meals.add(item);
        }
        result.put("meals", meals);

        List<Map<String, String>> categories = new ArrayList<>();
        for (DishCategory c : DishCategory.values()) {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("code", c.getCode());
            item.put("label", c.getLabel());
            categories.add(item);
        }
        result.put("categories", categories);
        return Result.success(result);
    }
}
