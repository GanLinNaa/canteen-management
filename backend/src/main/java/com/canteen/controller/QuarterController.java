package com.canteen.controller;

import com.canteen.common.result.Result;
import com.canteen.dto.QuarterDTO;
import com.canteen.service.QuarterService;
import com.canteen.vo.QuarterGenerateVO;
import com.canteen.vo.QuarterVO;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

/**
 * 季度管理接口
 */
@RestController
@RequestMapping("/api/quarter")
public class QuarterController {

    private final QuarterService quarterService;

    public QuarterController(QuarterService quarterService) {
        this.quarterService = quarterService;
    }

    /**
     * 季度列表（含各周状态、成本统计）
     */
    @GetMapping("/list")
    public Result<List<QuarterVO>> list() {
        return Result.success(quarterService.list());
    }

    /**
     * 季度详情
     */
    @GetMapping("/{id}")
    public Result<QuarterVO> detail(@PathVariable Long id) {
        return Result.success(quarterService.detail(id));
    }

    /**
     * 新建季度
     */
    @PostMapping
    public Result<QuarterVO> create(@RequestBody QuarterDTO dto) {
        return Result.success("创建成功", quarterService.create(dto));
    }

    /**
     * 修改季度
     */
    @PutMapping
    public Result<QuarterVO> update(@RequestBody QuarterDTO dto) {
        return Result.success("修改成功", quarterService.update(dto));
    }

    /**
     * 删除季度
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        quarterService.delete(id);
        return Result.success("删除成功", null);
    }

    /**
     * 批量生成季度内所有未发布周的食谱
     */
    @PostMapping("/{id}/generate")
    public Result<QuarterGenerateVO> generate(@PathVariable Long id) {
        return Result.success("生成完成", quarterService.generate(id));
    }

    /**
     * 一键发布季度内所有草稿周
     */
    @PostMapping("/{id}/publish")
    public Result<Integer> publish(@PathVariable Long id) {
        int weeks = quarterService.publish(id);
        return Result.success("已发布 " + weeks + " 周", weeks);
    }

    /**
     * 撤回发布季度内所有已发布的周
     */
    @PostMapping("/{id}/unpublish")
    public Result<Integer> unpublish(@PathVariable Long id) {
        int weeks = quarterService.unpublish(id);
        return Result.success("已撤回 " + weeks + " 周", weeks);
    }

    /**
     * 导出季度汇总 Excel
     */
    @GetMapping("/{id}/export")
    public void export(@PathVariable Long id, HttpServletResponse response) throws IOException {
        quarterService.export(id, response);
    }
}
