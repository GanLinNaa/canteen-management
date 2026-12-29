package com.canteen.controller;

import com.canteen.common.result.PageResult;
import com.canteen.common.result.Result;
import com.canteen.dto.DishDTO;
import com.canteen.entity.Dish;
import com.canteen.service.DishExcelService;
import com.canteen.service.DishService;
import com.canteen.vo.DishVO;
import com.canteen.vo.ImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 菜品接口
 */
@RestController
@RequestMapping("/api/dish")
public class DishController {

    private final DishService dishService;
    private final DishExcelService dishExcelService;

    public DishController(DishService dishService, DishExcelService dishExcelService) {
        this.dishService = dishService;
        this.dishExcelService = dishExcelService;
    }

    @GetMapping("/page")
    public Result<PageResult<DishVO>> page(@RequestParam(defaultValue = "1") long pageNum,
                                           @RequestParam(defaultValue = "10") long pageSize,
                                           @RequestParam(required = false) String name,
                                           @RequestParam(required = false) String category) {
        return Result.success(dishService.page(pageNum, pageSize, name, category));
    }

    /**
     * 菜品统计（总数/启用/停用）
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.success(dishService.stats());
    }

    @GetMapping("/{id}")
    public Result<DishVO> getById(@PathVariable Long id) {
        return Result.success(dishService.getById(id));
    }

    @PostMapping
    public Result<DishVO> create(@Valid @RequestBody DishDTO dto) {
        return Result.success("新增成功", dishService.create(dto));
    }

    @PutMapping
    public Result<DishVO> update(@Valid @RequestBody DishDTO dto) {
        return Result.success("修改成功", dishService.update(dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        dishService.delete(id);
        return Result.success("删除成功", null);
    }

    @GetMapping("/list/{category}")
    public Result<List<Dish>> listEnabled(@PathVariable String category) {
        return Result.success(dishService.listEnabledByCategory(category));
    }

    // ---------- 导入导出 ----------

    @GetMapping("/template")
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        dishExcelService.downloadTemplate(response);
    }

    @PostMapping("/import")
    public Result<ImportResultVO> importExcel(@RequestParam("file") MultipartFile file) throws IOException {
        return Result.success("导入完成", dishExcelService.importExcel(file));
    }

    @GetMapping("/export/{id}")
    public void exportDish(@PathVariable Long id, HttpServletResponse response) throws IOException {
        dishExcelService.exportDish(id, response);
    }
}
