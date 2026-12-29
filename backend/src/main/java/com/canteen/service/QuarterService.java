package com.canteen.service;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.alibaba.excel.write.merge.OnceAbsoluteMergeStrategy;
import com.alibaba.excel.write.style.row.SimpleRowHeightStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.canteen.common.constant.WeekMenuStatus;
import com.canteen.common.exception.BusinessException;
import com.canteen.dto.QuarterDTO;
import com.canteen.entity.Dish;
import com.canteen.entity.Quarter;
import com.canteen.entity.WeekMenu;
import com.canteen.mapper.DishMapper;
import com.canteen.mapper.QuarterMapper;
import com.canteen.mapper.WeekMenuMapper;
import com.canteen.util.ExcelStyleUtil;
import com.canteen.vo.GenerateResultVO;
import com.canteen.vo.QuarterGenerateVO;
import com.canteen.vo.QuarterVO;
import com.canteen.vo.QuarterWeekVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 季度服务：季度配置（起始周~结束周）、周状态统计、批量生成/发布、汇总导出
 */
@Service
public class QuarterService {

    private static final String[] DAY_LABELS = {"", "周一", "周二", "周三", "周四", "周五", "周六", "周日"};
    private static final String[] MEAL_LABELS = {"早餐", "午餐", "晚餐"};
    private static final String[] MEAL_CODES = {"早", "中", "晚"};
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final QuarterMapper quarterMapper;
    private final WeekMenuMapper weekMenuMapper;
    private final DishMapper dishMapper;
    private final WeekMenuService weekMenuService;

    public QuarterService(QuarterMapper quarterMapper, WeekMenuMapper weekMenuMapper,
                          DishMapper dishMapper, WeekMenuService weekMenuService) {
        this.quarterMapper = quarterMapper;
        this.weekMenuMapper = weekMenuMapper;
        this.dishMapper = dishMapper;
        this.weekMenuService = weekMenuService;
    }

    // ---------- 查询 ----------

    /**
     * 季度列表（含进度、成本统计与各周状态）
     */
    public List<QuarterVO> list() {
        List<Quarter> quarters = quarterMapper.selectList(
                new LambdaQueryWrapper<Quarter>().orderByDesc(Quarter::getStartWeekDate));
        Map<Long, BigDecimal> priceCache = new HashMap<>();
        return quarters.stream().map(q -> buildVO(q, priceCache)).collect(Collectors.toList());
    }

    /**
     * 季度详情
     */
    public QuarterVO detail(Long id) {
        Quarter quarter = getOrThrow(id);
        return buildVO(quarter, new HashMap<>());
    }

    // ---------- 增删改 ----------

    /**
     * 新建季度
     */
    @Transactional(rollbackFor = Exception.class)
    public QuarterVO create(QuarterDTO dto) {
        Quarter quarter = new Quarter();
        applyAndValidate(quarter, dto);
        quarterMapper.insert(quarter);
        return detail(quarter.getId());
    }

    /**
     * 修改季度
     */
    @Transactional(rollbackFor = Exception.class)
    public QuarterVO update(QuarterDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException(400, "缺少季度 ID");
        }
        Quarter quarter = getOrThrow(dto.getId());
        applyAndValidate(quarter, dto);
        quarterMapper.updateById(quarter);
        return detail(quarter.getId());
    }

    /**
     * 删除季度（仅删除季度配置，已生成的周食谱保留）
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getOrThrow(id);
        quarterMapper.deleteById(id);
    }

    // ---------- 批量生成 / 发布 ----------

    /**
     * 批量生成季度内所有未发布周的食谱（已发布的周自动跳过，不覆盖）
     */
    @Transactional(rollbackFor = Exception.class)
    public QuarterGenerateVO generate(Long id) {
        Quarter quarter = getOrThrow(id);
        List<LocalDate> mondays = weekMondays(quarter);
        Set<String> warningSet = new LinkedHashSet<>();
        int generatedWeeks = 0;
        int skipped = 0;
        int totalDishes = 0;

        for (LocalDate monday : mondays) {
            Long publishedCount = weekMenuMapper.selectCount(new LambdaQueryWrapper<WeekMenu>()
                    .eq(WeekMenu::getWeekStartDate, monday)
                    .eq(WeekMenu::getStatus, WeekMenuStatus.PUBLISHED.getCode()));
            if (publishedCount != null && publishedCount > 0) {
                skipped++;
                continue;
            }
            GenerateResultVO result = weekMenuService.generate(monday);
            generatedWeeks++;
            totalDishes += result.getTotalCount();
            if (result.getWarnings() != null) {
                warningSet.addAll(result.getWarnings());
            }
        }
        return new QuarterGenerateVO(mondays.size(), generatedWeeks, skipped, totalDishes, new ArrayList<>(warningSet));
    }

    /**
     * 一键发布季度内所有草稿周
     *
     * @return 实际发布的周数
     */
    @Transactional(rollbackFor = Exception.class)
    public int publish(Long id) {
        Quarter quarter = getOrThrow(id);
        int publishedCount = 0;
        for (LocalDate monday : weekMondays(quarter)) {
            Long draftCount = weekMenuMapper.selectCount(new LambdaQueryWrapper<WeekMenu>()
                    .eq(WeekMenu::getWeekStartDate, monday)
                    .eq(WeekMenu::getStatus, WeekMenuStatus.DRAFT.getCode()));
            if (draftCount != null && draftCount > 0) {
                weekMenuService.publish(monday);
                publishedCount++;
            }
        }
        return publishedCount;
    }

    /**
     * 撤回发布季度内所有已发布的周
     *
     * @return 实际撤回的周数
     */
    @Transactional(rollbackFor = Exception.class)
    public int unpublish(Long id) {
        Quarter quarter = getOrThrow(id);
        int count = 0;
        for (LocalDate monday : weekMondays(quarter)) {
            Long publishedCount = weekMenuMapper.selectCount(new LambdaQueryWrapper<WeekMenu>()
                    .eq(WeekMenu::getWeekStartDate, monday)
                    .eq(WeekMenu::getStatus, WeekMenuStatus.PUBLISHED.getCode()));
            if (publishedCount != null && publishedCount > 0) {
                weekMenuService.unpublish(monday);
                count++;
            }
        }
        return count;
    }

    // ---------- 导出 ----------

    /**
     * 导出季度汇总 Excel：Sheet1 每周状态/菜品数/成本；Sheet2 全季度食谱明细
     */
    public void export(Long id, HttpServletResponse response) throws IOException {
        Quarter quarter = getOrThrow(id);
        QuarterVO vo = buildVO(quarter, new HashMap<>());

        // Sheet1：季度汇总
        String title = quarter.getName() + " 食谱汇总（" + quarter.getStartWeekDate().format(DATE_FMT)
                + " 至 " + quarter.getEndWeekDate().plusDays(6).format(DATE_FMT) + "）";
        List<List<String>> summaryHead = new ArrayList<>();
        summaryHead.add(Arrays.asList(title, "周次"));
        summaryHead.add(Arrays.asList("", "起始日"));
        summaryHead.add(Arrays.asList("", "结束日"));
        summaryHead.add(Arrays.asList("", "状态"));
        summaryHead.add(Arrays.asList("", "菜品数"));
        summaryHead.add(Arrays.asList("", "成本(元)"));

        List<List<Object>> summaryData = new ArrayList<>();
        for (QuarterWeekVO w : vo.getWeeks()) {
            summaryData.add(Arrays.asList(
                    "第" + w.getWeekNo() + "周",
                    w.getWeekStartDate().format(DATE_FMT),
                    w.getWeekEndDate().format(DATE_FMT),
                    statusLabel(w.getStatus()),
                    w.getDishCount(),
                    "¥" + w.getCost().setScale(2, RoundingMode.HALF_UP)
            ));
        }
        summaryData.add(Arrays.asList("合计", "", "", "", vo.getTotalDishes(),
                "¥" + vo.getTotalCost().setScale(2, RoundingMode.HALF_UP)));

        // Sheet2：食谱明细
        String detailTitle = quarter.getName() + " 食谱明细";
        List<List<String>> detailHead = new ArrayList<>();
        detailHead.add(Arrays.asList(detailTitle, "周次"));
        detailHead.add(Arrays.asList("", "星期"));
        detailHead.add(Arrays.asList("", "餐次"));
        detailHead.add(Arrays.asList("", "类别"));
        detailHead.add(Arrays.asList("", "菜品"));
        detailHead.add(Arrays.asList("", "成本(元)"));

        List<WeekMenu> menus = weekMenuMapper.selectList(new LambdaQueryWrapper<WeekMenu>()
                .ge(WeekMenu::getWeekStartDate, quarter.getStartWeekDate())
                .le(WeekMenu::getWeekStartDate, quarter.getEndWeekDate())
                .orderByAsc(WeekMenu::getWeekStartDate)
                .orderByAsc(WeekMenu::getDayOfWeek)
                .orderByAsc(WeekMenu::getMealType));
        Map<Long, BigDecimal> priceCache = new HashMap<>();
        List<List<Object>> detailData = new ArrayList<>();
        BigDecimal detailTotal = BigDecimal.ZERO;
        for (WeekMenu m : menus) {
            int weekNo = (int) (ChronoUnit.WEEKS.between(quarter.getStartWeekDate(), m.getWeekStartDate()) + 1);
            BigDecimal price = dishPrice(m.getDishId(), priceCache);
            detailTotal = detailTotal.add(price);
            detailData.add(Arrays.asList(
                    "第" + weekNo + "周",
                    DAY_LABELS[m.getDayOfWeek()],
                    mealLabel(m.getMealType()),
                    m.getCategory(),
                    m.getDishName(),
                    "¥" + price.setScale(2, RoundingMode.HALF_UP)
            ));
        }
        detailData.add(Arrays.asList("合计", "", "", "", "", "¥" + detailTotal.setScale(2, RoundingMode.HALF_UP)));

        String fileName = "季度食谱_" + quarter.getName() + ".xlsx";
        setExcelResponse(response, fileName);

        ExcelWriter writer = EasyExcel.write(response.getOutputStream()).automaticMergeHead(false).build();
        WriteSheet summarySheet = EasyExcel.writerSheet(0, "季度汇总")
                .head(summaryHead)
                .registerWriteHandler(new OnceAbsoluteMergeStrategy(0, 0, 0, 5))
                .registerWriteHandler(ExcelStyleUtil.buildStyle())
                .registerWriteHandler(new SimpleRowHeightStyleStrategy((short) 32, (short) 24))
                .registerWriteHandler(new ExcelStyleUtil.FixedColumnWidthStrategy(new int[]{12, 16, 16, 12, 10, 14}))
                .build();
        writer.write(summaryData, summarySheet);

        WriteSheet detailSheet = EasyExcel.writerSheet(1, "食谱明细")
                .head(detailHead)
                .registerWriteHandler(new OnceAbsoluteMergeStrategy(0, 0, 0, 5))
                .registerWriteHandler(ExcelStyleUtil.buildStyle())
                .registerWriteHandler(new SimpleRowHeightStyleStrategy((short) 32, (short) 22))
                .registerWriteHandler(new ExcelStyleUtil.FixedColumnWidthStrategy(new int[]{12, 10, 10, 10, 26, 12}))
                .build();
        writer.write(detailData, detailSheet);
        writer.finish();
    }

    // ---------- 内部方法 ----------

    private Quarter getOrThrow(Long id) {
        Quarter quarter = quarterMapper.selectById(id);
        if (quarter == null) {
            throw new BusinessException(404, "季度不存在");
        }
        return quarter;
    }

    /**
     * 校验并填充季度字段：名称非空、起止周合法、范围不超限、不与已有季度重叠、名称不重复
     */
    private void applyAndValidate(Quarter quarter, QuarterDTO dto) {
        String name = dto.getName() == null ? "" : dto.getName().trim();
        if (name.isEmpty()) {
            throw new BusinessException(400, "请填写季度名称");
        }
        if (dto.getStartWeekDate() == null || dto.getEndWeekDate() == null) {
            throw new BusinessException(400, "请选择起始周和结束周");
        }
        LocalDate start = WeekMenuService.toMonday(dto.getStartWeekDate());
        LocalDate end = WeekMenuService.toMonday(dto.getEndWeekDate());
        if (end.isBefore(start)) {
            throw new BusinessException(400, "结束周不能早于起始周");
        }
        long weekCount = ChronoUnit.WEEKS.between(start, end) + 1;
        if (weekCount > 60) {
            throw new BusinessException(400, "单个季度最多支持 60 周");
        }

        // 周范围重叠校验
        LambdaQueryWrapper<Quarter> overlapWrapper = new LambdaQueryWrapper<Quarter>()
                .le(Quarter::getStartWeekDate, end)
                .ge(Quarter::getEndWeekDate, start);
        if (quarter.getId() != null) {
            overlapWrapper.ne(Quarter::getId, quarter.getId());
        }
        Long overlapCount = quarterMapper.selectCount(overlapWrapper);
        if (overlapCount != null && overlapCount > 0) {
            throw new BusinessException(409, "所选周范围与已有季度重叠，请调整起始周或结束周");
        }

        // 同名校验
        LambdaQueryWrapper<Quarter> nameWrapper = new LambdaQueryWrapper<Quarter>().eq(Quarter::getName, name);
        if (quarter.getId() != null) {
            nameWrapper.ne(Quarter::getId, quarter.getId());
        }
        Long sameName = quarterMapper.selectCount(nameWrapper);
        if (sameName != null && sameName > 0) {
            throw new BusinessException(409, "已存在同名季度：" + name);
        }

        quarter.setName(name);
        quarter.setStartWeekDate(start);
        quarter.setEndWeekDate(end);
        quarter.setRemark(dto.getRemark());
    }

    private List<LocalDate> weekMondays(Quarter quarter) {
        List<LocalDate> list = new ArrayList<>();
        for (LocalDate d = quarter.getStartWeekDate(); !d.isAfter(quarter.getEndWeekDate()); d = d.plusWeeks(1)) {
            list.add(d);
        }
        return list;
    }

    private QuarterVO buildVO(Quarter quarter, Map<Long, BigDecimal> priceCache) {
        QuarterVO vo = new QuarterVO();
        vo.setId(quarter.getId());
        vo.setName(quarter.getName());
        vo.setStartWeekDate(quarter.getStartWeekDate());
        vo.setEndWeekDate(quarter.getEndWeekDate());
        vo.setRemark(quarter.getRemark());
        vo.setCreateTime(quarter.getCreateTime());

        List<LocalDate> mondays = weekMondays(quarter);
        List<WeekMenu> menus = weekMenuMapper.selectList(new LambdaQueryWrapper<WeekMenu>()
                .ge(WeekMenu::getWeekStartDate, quarter.getStartWeekDate())
                .le(WeekMenu::getWeekStartDate, quarter.getEndWeekDate()));
        Map<LocalDate, List<WeekMenu>> byWeek = menus.stream()
                .collect(Collectors.groupingBy(WeekMenu::getWeekStartDate));

        int publishedWeeks = 0;
        int draftWeeks = 0;
        int emptyWeeks = 0;
        int totalDishes = 0;
        BigDecimal totalCost = BigDecimal.ZERO;
        List<QuarterWeekVO> weeks = new ArrayList<>();

        for (int i = 0; i < mondays.size(); i++) {
            LocalDate monday = mondays.get(i);
            List<WeekMenu> rows = byWeek.getOrDefault(monday, Collections.emptyList());
            BigDecimal cost = BigDecimal.ZERO;
            boolean published = false;
            for (WeekMenu m : rows) {
                cost = cost.add(dishPrice(m.getDishId(), priceCache));
                if (WeekMenuStatus.PUBLISHED.getCode().equals(m.getStatus())) {
                    published = true;
                }
            }
            String status;
            if (rows.isEmpty()) {
                status = "empty";
                emptyWeeks++;
            } else if (published) {
                status = "published";
                publishedWeeks++;
            } else {
                status = "draft";
                draftWeeks++;
            }
            QuarterWeekVO w = new QuarterWeekVO();
            w.setWeekNo(i + 1);
            w.setWeekStartDate(monday);
            w.setWeekEndDate(monday.plusDays(6));
            w.setStatus(status);
            w.setDishCount(rows.size());
            w.setCost(cost.setScale(2, RoundingMode.HALF_UP));
            weeks.add(w);
            totalDishes += rows.size();
            totalCost = totalCost.add(cost);
        }

        vo.setWeekCount(mondays.size());
        vo.setPublishedWeeks(publishedWeeks);
        vo.setDraftWeeks(draftWeeks);
        vo.setEmptyWeeks(emptyWeeks);
        vo.setTotalDishes(totalDishes);
        vo.setTotalCost(totalCost.setScale(2, RoundingMode.HALF_UP));
        vo.setWeeks(weeks);
        return vo;
    }

    private BigDecimal dishPrice(Long dishId, Map<Long, BigDecimal> cache) {
        if (dishId == null) {
            return BigDecimal.ZERO;
        }
        return cache.computeIfAbsent(dishId, id -> {
            Dish dish = dishMapper.selectById(id);
            return dish != null && dish.getPrice() != null ? dish.getPrice() : BigDecimal.ZERO;
        });
    }

    private String statusLabel(String status) {
        switch (status) {
            case "published":
                return "已发布";
            case "draft":
                return "草稿";
            default:
                return "未生成";
        }
    }

    private String mealLabel(String mealType) {
        for (int i = 0; i < MEAL_CODES.length; i++) {
            if (MEAL_CODES[i].equals(mealType)) {
                return MEAL_LABELS[i];
            }
        }
        return mealType;
    }

    private void setExcelResponse(HttpServletResponse response, String fileName) throws UnsupportedEncodingException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encoded);
    }
}
