package com.canteen.service;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canteen.common.constant.DishCategory;
import com.canteen.common.constant.MealType;
import com.canteen.common.constant.WeekMenuStatus;
import com.canteen.common.exception.BusinessException;
import com.canteen.dto.WeekMenuCellDTO;
import com.canteen.dto.WeekMenuGenerateDTO;
import com.canteen.entity.Dish;
import com.canteen.entity.MenuRule;
import com.canteen.entity.WeekMenu;
import com.canteen.mapper.DishMapper;
import com.canteen.mapper.MenuRuleMapper;
import com.canteen.mapper.WeekMenuMapper;
import com.canteen.util.WeekMenuExportRow;
import com.canteen.vo.GenerateResultVO;
import com.canteen.vo.WeekMenuVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 周食谱服务：自动生成、手动编辑、发布、导出
 */
@Service
public class WeekMenuService {

    private static final String[] DAY_LABELS = {"", "周一", "周二", "周三", "周四", "周五", "周六", "周日"};

    private final WeekMenuMapper weekMenuMapper;
    private final MenuRuleMapper menuRuleMapper;
    private final DishMapper dishMapper;
    private final SysConfigService sysConfigService;

    public WeekMenuService(WeekMenuMapper weekMenuMapper, MenuRuleMapper menuRuleMapper,
                           DishMapper dishMapper, SysConfigService sysConfigService) {
        this.weekMenuMapper = weekMenuMapper;
        this.menuRuleMapper = menuRuleMapper;
        this.dishMapper = dishMapper;
        this.sysConfigService = sysConfigService;
    }

    /**
     * 查询某周的食谱（按星期、餐次、类别组织）
     */
    public List<WeekMenuVO> listByWeek(LocalDate weekStartDate) {
        if (weekStartDate == null) {
            weekStartDate = currentWeekStart();
        }
        List<WeekMenu> menus = weekMenuMapper.selectList(
                new LambdaQueryWrapper<WeekMenu>()
                        .eq(WeekMenu::getWeekStartDate, weekStartDate)
                        .orderByAsc(WeekMenu::getDayOfWeek)
                        .orderByAsc(WeekMenu::getMealType));
        Map<Long, BigDecimal> priceCache = new HashMap<>();
        List<WeekMenuVO> vos = new ArrayList<>();
        for (WeekMenu m : menus) {
            BigDecimal price = BigDecimal.ZERO;
            if (m.getDishId() != null) {
                price = priceCache.computeIfAbsent(m.getDishId(), id -> {
                    Dish dish = dishMapper.selectById(id);
                    return dish != null ? dish.getPrice() : BigDecimal.ZERO;
                });
            }
            vos.add(WeekMenuVO.from(m, price));
        }
        return vos;
    }

    /**
     * 生成指定周（默认下一周）的食谱
     * 逻辑：按 menu_rule 每个餐次每类别随机抽取 N 道，同一菜品本周不重复（可配置 maxRepeatPerWeek）
     */
    @Transactional(rollbackFor = Exception.class)
    public GenerateResultVO generate(LocalDate weekStartDate) {
        if (weekStartDate == null) {
            weekStartDate = currentWeekStart().plusWeeks(1);
        }
        weekStartDate = toMonday(weekStartDate);

        // 删除该周已有的草稿，重新生成
        weekMenuMapper.delete(new LambdaQueryWrapper<WeekMenu>().eq(WeekMenu::getWeekStartDate, weekStartDate));

        int maxRepeat = sysConfigService.getIntValue("max_repeat_per_week", 1);
        List<MenuRule> rules = menuRuleMapper.selectList(null);
        List<String> warnings = new ArrayList<>();
        int total = 0;

        // 本周已使用的菜品（用于去重，key=菜品ID, value=使用次数）
        Map<Long, Integer> usedCount = new HashMap<>();
        Random random = new Random();

        // 按餐次分组规则
        Map<String, List<MenuRule>> rulesByMeal = rules.stream()
                .collect(Collectors.groupingBy(MenuRule::getMealType));

        for (int day = 1; day <= 7; day++) {
            for (MealType meal : MealType.values()) {
                List<MenuRule> mealRules = rulesByMeal.getOrDefault(meal.getLabel(), Collections.emptyList());
                for (MenuRule rule : mealRules) {
                    if (rule.getQuantity() == null || rule.getQuantity() <= 0) {
                        continue;
                    }
                    String category = rule.getCategory();
                    List<Dish> candidates = dishMapper.selectList(new LambdaQueryWrapper<Dish>()
                            .eq(Dish::getCategory, category)
                            .eq(Dish::getStatus, 1));
                    if (candidates.isEmpty()) {
                        warnings.add(String.format("%s %s：类别「%s」无可用菜品", DAY_LABELS[day], meal.getLabel(), category));
                        continue;
                    }
                    // 按 maxRepeat 过滤（使用次数已达上限的菜品排除）
                    List<Dish> available = candidates.stream()
                            .filter(d -> usedCount.getOrDefault(d.getId(), 0) < maxRepeat)
                            .collect(Collectors.toList());
                    if (available.isEmpty()) {
                        // 该类别菜品都已达重复上限，降级为全部候选
                        available = candidates;
                        warnings.add(String.format("%s %s：类别「%s」菜品不足，已允许重复",
                                DAY_LABELS[day], meal.getLabel(), category));
                    }

                    int need = rule.getQuantity();
                    List<Dish> chosen = randomPick(available, need, random);
                    if (chosen.size() < need) {
                        warnings.add(String.format("%s %s：类别「%s」菜品不足，需要 %d 道，仅抽取 %d 道",
                                DAY_LABELS[day], meal.getLabel(), category, need, chosen.size()));
                    }
                    for (Dish dish : chosen) {
                        WeekMenu menu = new WeekMenu();
                        menu.setWeekStartDate(weekStartDate);
                        menu.setDayOfWeek(day);
                        menu.setMealType(meal.getLabel());
                        menu.setCategory(category);
                        menu.setDishId(dish.getId());
                        menu.setDishName(dish.getName());
                        menu.setStatus(WeekMenuStatus.DRAFT.getCode());
                        weekMenuMapper.insert(menu);
                        usedCount.merge(dish.getId(), 1, Integer::sum);
                        total++;
                    }
                }
            }
        }
        return new GenerateResultVO(total, warnings);
    }

    /**
     * 手动编辑某个格子：替换/新增/删除
     */
    @Transactional(rollbackFor = Exception.class)
    public void editCell(WeekMenuCellDTO dto) {
        if (dto.getWeekStartDate() == null || dto.getDayOfWeek() == null
                || dto.getMealType() == null || dto.getCategory() == null) {
            throw new BusinessException("参数不完整");
        }
        LambdaQueryWrapper<WeekMenu> wrapper = new LambdaQueryWrapper<WeekMenu>()
                .eq(WeekMenu::getWeekStartDate, toMonday(dto.getWeekStartDate()))
                .eq(WeekMenu::getDayOfWeek, dto.getDayOfWeek())
                .eq(WeekMenu::getMealType, dto.getMealType())
                .eq(WeekMenu::getCategory, dto.getCategory());
        List<WeekMenu> existing = weekMenuMapper.selectList(wrapper);

        if (dto.getDishId() == null) {
            // 删除该格
            for (WeekMenu m : existing) {
                weekMenuMapper.deleteById(m.getId());
            }
            return;
        }

        Dish dish = dishMapper.selectById(dto.getDishId());
        if (dish == null) {
            throw new BusinessException(404, "菜品不存在");
        }

        if (existing.isEmpty()) {
            // 新增
            WeekMenu menu = new WeekMenu();
            menu.setWeekStartDate(toMonday(dto.getWeekStartDate()));
            menu.setDayOfWeek(dto.getDayOfWeek());
            menu.setMealType(dto.getMealType());
            menu.setCategory(dish.getCategory());
            menu.setDishId(dish.getId());
            menu.setDishName(dish.getName());
            menu.setStatus(WeekMenuStatus.DRAFT.getCode());
            weekMenuMapper.insert(menu);
        } else {
            // 替换（取第一条）
            WeekMenu menu = existing.get(0);
            menu.setDishId(dish.getId());
            menu.setDishName(dish.getName());
            menu.setCategory(dish.getCategory());
            weekMenuMapper.updateById(menu);
        }
    }

    /**
     * 发布某周食谱：draft -> published
     */
    @Transactional(rollbackFor = Exception.class)
    public void publish(LocalDate weekStartDate) {
        if (weekStartDate == null) {
            weekStartDate = currentWeekStart();
        }
        List<WeekMenu> menus = weekMenuMapper.selectList(
                new LambdaQueryWrapper<WeekMenu>().eq(WeekMenu::getWeekStartDate, toMonday(weekStartDate)));
        for (WeekMenu m : menus) {
            m.setStatus(WeekMenuStatus.PUBLISHED.getCode());
            weekMenuMapper.updateById(m);
        }
    }

    /**
     * 导出周食谱 Excel：星期 × 餐次 二维表 + 成本统计
     */
    public void export(LocalDate weekStartDate, HttpServletResponse response) throws IOException {
        if (weekStartDate == null) {
            weekStartDate = currentWeekStart();
        }
        weekStartDate = toMonday(weekStartDate);

        List<WeekMenu> menus = weekMenuMapper.selectList(
                new LambdaQueryWrapper<WeekMenu>()
                        .eq(WeekMenu::getWeekStartDate, weekStartDate)
                        .orderByAsc(WeekMenu::getDayOfWeek)
                        .orderByAsc(WeekMenu::getMealType));

        // 组织为 行（明细）用于导出
        List<WeekMenuExportRow> rows = new ArrayList<>();
        Map<Long, BigDecimal> priceCache = new HashMap<>();
        BigDecimal weekTotal = BigDecimal.ZERO;

        for (WeekMenu m : menus) {
            BigDecimal price = BigDecimal.ZERO;
            if (m.getDishId() != null) {
                price = priceCache.computeIfAbsent(m.getDishId(), id -> {
                    Dish dish = dishMapper.selectById(id);
                    return dish != null ? dish.getPrice() : BigDecimal.ZERO;
                });
                weekTotal = weekTotal.add(price);
            }
            WeekMenuExportRow row = new WeekMenuExportRow();
            row.setDayOfWeek(DAY_LABELS[m.getDayOfWeek()]);
            row.setMealType(m.getMealType());
            row.setCategory(m.getCategory());
            row.setDishName(m.getDishName());
            row.setPrice(price);
            rows.add(row);
        }

        // 追加合计行
        WeekMenuExportRow totalRow = new WeekMenuExportRow();
        totalRow.setDayOfWeek("合计");
        totalRow.setMealType("");
        totalRow.setCategory("");
        totalRow.setDishName("");
        totalRow.setPrice(weekTotal.setScale(2, java.math.RoundingMode.HALF_UP));
        rows.add(totalRow);

        String fileName = "周食谱_" + weekStartDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".xlsx";
        setExcelResponse(response, fileName);
        EasyExcel.write(response.getOutputStream(), WeekMenuExportRow.class)
                .sheet("周食谱")
                .doWrite(rows);
    }

    // ---------- 工具方法 ----------

    private List<Dish> randomPick(List<Dish> source, int n, Random random) {
        List<Dish> copy = new ArrayList<>(source);
        Collections.shuffle(copy, random);
        return copy.subList(0, Math.min(n, copy.size()));
    }

    public static LocalDate currentWeekStart() {
        return LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public static LocalDate toMonday(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private void setExcelResponse(HttpServletResponse response, String fileName) throws UnsupportedEncodingException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encoded);
    }
}
