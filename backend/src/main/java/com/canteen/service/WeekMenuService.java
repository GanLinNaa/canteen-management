package com.canteen.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.write.merge.OnceAbsoluteMergeStrategy;
import com.alibaba.excel.write.style.row.AbstractRowHeightStyleStrategy;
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
import com.canteen.util.ExcelStyleUtil;
import com.canteen.vo.GenerateResultVO;
import com.canteen.vo.WeekMenuVO;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Row;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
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

        // 保护已发布的食谱：已发布的不允许直接覆盖，需先手动确认（前端二次确认后传 force 参数场景下仍会覆盖，
        // 这里仅对已发布状态做提示保护，避免误操作一键抹掉已发布数据）
        Long publishedCount = weekMenuMapper.selectCount(new LambdaQueryWrapper<WeekMenu>()
                .eq(WeekMenu::getWeekStartDate, weekStartDate)
                .eq(WeekMenu::getStatus, WeekMenuStatus.PUBLISHED.getCode()));
        if (publishedCount != null && publishedCount > 0) {
            throw new BusinessException(409, "该周食谱已发布，请先确认是否覆盖（如需覆盖请在发布页手动重新生成）");
        }

        // 删除该周已有的草稿，重新生成（物理删除，避免逻辑删除残留数据占用自增 ID）
        weekMenuMapper.deleteByWeekPhysical(weekStartDate);

        int maxRepeat = sysConfigService.getIntValue("max_repeat_per_week", 1);
        List<MenuRule> rules = menuRuleMapper.selectList(null);
        List<String> warnings = new ArrayList<>();
        // 使用 LinkedHashSet 聚合去重警告，避免同类别菜品不足时每条记录都重复告警
        Set<String> warningSet = new LinkedHashSet<>();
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
                        // 按类别聚合：无可用菜品只提示一次（不再逐日逐餐重复）
                        warningSet.add(String.format("类别「%s」无可用菜品（请先在菜品管理中新增该类别的菜品）", category));
                        continue;
                    }
                    // 按 maxRepeat 过滤（使用次数已达上限的菜品排除）
                    List<Dish> available = candidates.stream()
                            .filter(d -> usedCount.getOrDefault(d.getId(), 0) < maxRepeat)
                            .collect(Collectors.toList());
                    int need = rule.getQuantity();
                    List<Dish> chosen;
                    if (available.size() >= need) {
                        chosen = randomPick(available, need, random);
                    } else {
                        // 去重后可选的菜不足：先把可用的都选上，再从全部候选（不限重复次数）中补足，尽量满足本餐数量
                        chosen = new ArrayList<>(available);
                        if (available.isEmpty()) {
                            warningSet.add(String.format("类别「%s」菜品数量不足（现有 %d 道），已允许重复以满足生成需求",
                                    category, candidates.size()));
                        }
                        int stillNeed = need - chosen.size();
                        if (stillNeed > 0) {
                            List<Dish> remaining = new ArrayList<>(candidates);
                            remaining.removeAll(chosen);
                            Collections.shuffle(remaining, random);
                            int take = Math.min(stillNeed, remaining.size());
                            chosen.addAll(remaining.subList(0, take));
                        }
                        if (chosen.size() < need) {
                            warningSet.add(String.format("类别「%s」菜品数量不足（现有 %d 道，需要 %d 道），部分餐次无法足量抽取",
                                    category, candidates.size(), need));
                        } else if (!available.isEmpty()) {
                            warningSet.add(String.format("类别「%s」菜品数量不足（现有 %d 道，需要 %d 道），已允许重复以满足生成需求",
                                    category, candidates.size(), need));
                        }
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
        warnings.addAll(warningSet);
        return new GenerateResultVO(total, weekStartDate, warnings);
    }

    /**
     * 手动编辑某个格子：替换/新增/删除
     */
    @Transactional(rollbackFor = Exception.class)
    public void editCell(WeekMenuCellDTO dto) {
        if (dto.getWeekStartDate() == null || dto.getDayOfWeek() == null
                || dto.getMealType() == null || dto.getCategory() == null) {
            throw new BusinessException(400, "参数不完整");
        }
        LocalDate monday = toMonday(dto.getWeekStartDate());

        // 已发布的周不允许任何编辑（替换/新增/删除）
        Long publishedCount = weekMenuMapper.selectCount(new LambdaQueryWrapper<WeekMenu>()
                .eq(WeekMenu::getWeekStartDate, monday)
                .eq(WeekMenu::getStatus, WeekMenuStatus.PUBLISHED.getCode()));
        if (publishedCount != null && publishedCount > 0) {
            throw new BusinessException(409, "该周食谱已发布，不能编辑");
        }

        LambdaQueryWrapper<WeekMenu> wrapper = new LambdaQueryWrapper<WeekMenu>()
                .eq(WeekMenu::getWeekStartDate, monday)
                .eq(WeekMenu::getDayOfWeek, dto.getDayOfWeek())
                .eq(WeekMenu::getMealType, dto.getMealType())
                .eq(WeekMenu::getCategory, dto.getCategory());
        List<WeekMenu> existing = weekMenuMapper.selectList(wrapper);

        if (dto.getDishId() == null) {
            // 删除该格（物理删除，避免残留脏数据）
            for (WeekMenu m : existing) {
                weekMenuMapper.deleteByIdPhysical(m.getId());
            }
            return;
        }

        Dish dish = dishMapper.selectById(dto.getDishId());
        if (dish == null) {
            throw new BusinessException(404, "菜品不存在");
        }

        // 校验菜品类别与目标格子类别一致，避免把荤菜塞进素菜格子导致数据污染
        if (!dto.getCategory().equals(dish.getCategory())) {
            throw new BusinessException(400, "所选菜品类别「" + dish.getCategory() + "」与目标格子类别「" + dto.getCategory() + "」不一致");
        }

        if (existing.isEmpty()) {
            // 新增
            WeekMenu menu = new WeekMenu();
            menu.setWeekStartDate(monday);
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
        LocalDate monday = toMonday(weekStartDate);
        Long draftCount = weekMenuMapper.selectCount(new LambdaQueryWrapper<WeekMenu>()
                .eq(WeekMenu::getWeekStartDate, monday)
                .eq(WeekMenu::getStatus, WeekMenuStatus.DRAFT.getCode()));
        if (draftCount == null || draftCount == 0) {
            throw new BusinessException(400, "该周没有可发布的草稿食谱");
        }
        weekMenuMapper.updateStatusByWeek(monday, WeekMenuStatus.PUBLISHED.getCode());
    }

    /**
     * 撤回发布某周食谱：published -> draft（撤回后可重新编辑/生成）
     */
    @Transactional(rollbackFor = Exception.class)
    public void unpublish(LocalDate weekStartDate) {
        if (weekStartDate == null) {
            weekStartDate = currentWeekStart();
        }
        LocalDate monday = toMonday(weekStartDate);
        Long publishedCount = weekMenuMapper.selectCount(new LambdaQueryWrapper<WeekMenu>()
                .eq(WeekMenu::getWeekStartDate, monday)
                .eq(WeekMenu::getStatus, WeekMenuStatus.PUBLISHED.getCode()));
        if (publishedCount == null || publishedCount == 0) {
            throw new BusinessException(400, "该周没有已发布的食谱");
        }
        weekMenuMapper.updateStatusByWeek(monday, WeekMenuStatus.DRAFT.getCode());
    }

    /**
     * 导出周食谱 Excel：规范二维表（行=餐次，列=周一~周日），每格列出菜品及类别，
     * 底部输出每日成本合计与本周总成本。
     */
    public void export(LocalDate weekStartDate, HttpServletResponse response) throws IOException {
        if (weekStartDate == null) {
            weekStartDate = currentWeekStart();
        }
        weekStartDate = toMonday(weekStartDate);
        LocalDate weekEndDate = weekStartDate.plusDays(6);

        List<WeekMenu> menus = weekMenuMapper.selectList(
                new LambdaQueryWrapper<WeekMenu>()
                        .eq(WeekMenu::getWeekStartDate, weekStartDate)
                        .orderByAsc(WeekMenu::getDayOfWeek)
                        .orderByAsc(WeekMenu::getMealType));

        // 菜品价格缓存，避免重复查库
        Map<Long, BigDecimal> priceCache = new HashMap<>();
        // 按「天-餐次」分组，保持顺序
        Map<String, List<WeekMenu>> grouped = new LinkedHashMap<>();
        // 每日成本合计
        Map<Integer, BigDecimal> dayTotals = new HashMap<>();
        BigDecimal weekTotal = BigDecimal.ZERO;

        for (WeekMenu m : menus) {
            grouped.computeIfAbsent(m.getDayOfWeek() + "-" + m.getMealType(), k -> new ArrayList<>()).add(m);
            BigDecimal price = m.getDishId() == null ? BigDecimal.ZERO : dishPrice(m.getDishId(), priceCache);
            weekTotal = weekTotal.add(price);
            dayTotals.merge(m.getDayOfWeek(), price, BigDecimal::add);
        }

        DateTimeFormatter mdFormatter = DateTimeFormatter.ofPattern("MM-dd");
        String title = "食堂周食谱（" + weekStartDate + " 至 " + weekEndDate + "）";

        // 两行表头：第一行跨列合并作为标题，第二行为列名
        List<List<String>> head = new ArrayList<>();
        head.add(Arrays.asList(title, "餐次"));
        for (int day = 1; day <= 7; day++) {
            LocalDate date = weekStartDate.plusDays(day - 1);
            head.add(Arrays.asList("", DAY_LABELS[day] + "\n" + date.format(mdFormatter)));
        }

        String[] mealLabels = {"早餐", "午餐", "晚餐"};
        String[] mealCodes = {"早", "中", "晚"};
        List<List<Object>> data = new ArrayList<>();

        for (int i = 0; i < mealLabels.length; i++) {
            List<Object> row = new ArrayList<>();
            row.add(mealLabels[i]);
            for (int day = 1; day <= 7; day++) {
                List<WeekMenu> cell = grouped.getOrDefault(day + "-" + mealCodes[i], Collections.emptyList());
                if (cell.isEmpty()) {
                    row.add("—");
                } else {
                    row.add(cell.stream()
                            .map(m -> m.getDishName() + "（" + m.getCategory() + "）")
                            .collect(Collectors.joining("\n")));
                }
            }
            data.add(row);
        }

        // 每日成本合计行
        List<Object> costRow = new ArrayList<>();
        costRow.add("当日成本合计");
        for (int day = 1; day <= 7; day++) {
            BigDecimal total = dayTotals.getOrDefault(day, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            costRow.add("¥" + total);
        }
        data.add(costRow);

        // 本周总成本行
        List<Object> totalRow = new ArrayList<>();
        totalRow.add("本周总成本");
        totalRow.add("¥" + weekTotal.setScale(2, RoundingMode.HALF_UP));
        for (int day = 2; day <= 7; day++) {
            totalRow.add("");
        }
        data.add(totalRow);

        String fileName = "周食谱_" + weekStartDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".xlsx";
        setExcelResponse(response, fileName);

        EasyExcel.write(response.getOutputStream())
                .head(head)
                .automaticMergeHead(false)
                .registerWriteHandler(new OnceAbsoluteMergeStrategy(0, 0, 0, 7))
                .registerWriteHandler(ExcelStyleUtil.buildStyle())
                .registerWriteHandler(new ExportRowHeightStrategy())
                .registerWriteHandler(new ExcelStyleUtil.FixedColumnWidthStrategy(new int[]{16, 27, 27, 27, 27, 27, 27, 27}))
                .sheet("周食谱")
                .doWrite(data);
    }

    private BigDecimal dishPrice(Long dishId, Map<Long, BigDecimal> cache) {
        return cache.computeIfAbsent(dishId, id -> {
            Dish dish = dishMapper.selectById(id);
            return dish != null && dish.getPrice() != null ? dish.getPrice() : BigDecimal.ZERO;
        });
    }

    /** 行高策略：表头 34，餐次数据行 110（容纳多道菜换行），合计行 30 */
    private static class ExportRowHeightStrategy extends AbstractRowHeightStyleStrategy {
        @Override
        protected void setHeadColumnHeight(Row row, int relativeRowIndex) {
            row.setHeightInPoints(34);
        }

        @Override
        protected void setContentColumnHeight(Row row, int relativeRowIndex) {
            row.setHeightInPoints(relativeRowIndex < 3 ? 110 : 30);
        }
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
