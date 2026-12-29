package com.canteen.controller;

import com.canteen.common.result.Result;
import com.canteen.dto.WeekMenuCellDTO;
import com.canteen.dto.WeekMenuGenerateDTO;
import com.canteen.service.WeekMenuService;
import com.canteen.vo.GenerateResultVO;
import com.canteen.vo.WeekMenuVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

/**
 * 周食谱接口
 */
@RestController
@RequestMapping("/api/week-menu")
public class WeekMenuController {

    private final WeekMenuService weekMenuService;

    public WeekMenuController(WeekMenuService weekMenuService) {
        this.weekMenuService = weekMenuService;
    }

    @GetMapping("/list")
    public Result<List<WeekMenuVO>> list(@RequestParam(required = false) LocalDate weekStartDate) {
        return Result.success(weekMenuService.listByWeek(weekStartDate));
    }

    @PostMapping("/generate")
    public Result<GenerateResultVO> generate(@RequestBody(required = false) WeekMenuGenerateDTO dto) {
        LocalDate weekStartDate = dto != null ? dto.getWeekStartDate() : null;
        return Result.success("生成完成", weekMenuService.generate(weekStartDate));
    }

    @PostMapping("/edit-cell")
    public Result<Void> editCell(@RequestBody WeekMenuCellDTO dto) {
        weekMenuService.editCell(dto);
        return Result.success("保存成功", null);
    }

    @PostMapping("/publish")
    public Result<Void> publish(@RequestParam(required = false) LocalDate weekStartDate) {
        weekMenuService.publish(weekStartDate);
        return Result.success("发布成功", null);
    }

    @PostMapping("/unpublish")
    public Result<Void> unpublish(@RequestParam(required = false) LocalDate weekStartDate) {
        weekMenuService.unpublish(weekStartDate);
        return Result.success("已撤回发布", null);
    }

    @GetMapping("/export")
    public void export(@RequestParam(required = false) LocalDate weekStartDate, HttpServletResponse response) throws IOException {
        weekMenuService.export(weekStartDate, response);
    }
}
