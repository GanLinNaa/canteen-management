package com.canteen.service;

import com.alibaba.excel.EasyExcel;
import com.canteen.common.constant.DishCategory;
import com.canteen.common.exception.BusinessException;
import com.canteen.dto.DishDTO;
import com.canteen.entity.Dish;
import com.canteen.entity.DishMaterial;
import com.canteen.mapper.DishMapper;
import com.canteen.mapper.DishMaterialMapper;
import com.canteen.util.DishImportRow;
import com.canteen.util.MaterialImportRow;
import com.canteen.vo.ImportResultVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 菜品 Excel 导入导出服务
 */
@Service
public class DishExcelService {

    private final DishMapper dishMapper;
    private final DishMaterialMapper materialMapper;

    public DishExcelService(DishMapper dishMapper, DishMaterialMapper materialMapper) {
        this.dishMapper = dishMapper;
        this.materialMapper = materialMapper;
    }

    /**
     * 下载导入模板：Sheet1 菜品基础信息 + Sheet2 配方明细
     */
    public void downloadTemplate(HttpServletResponse response) throws IOException {
        setExcelResponse(response, "菜品导入模板.xlsx");
        com.alibaba.excel.ExcelWriter writer = EasyExcel.write(response.getOutputStream()).build();
        com.alibaba.excel.write.metadata.WriteSheet sheet1 = EasyExcel.writerSheet(0, "菜品基础信息")
                .head(DishImportRow.class).build();
        com.alibaba.excel.write.metadata.WriteSheet sheet2 = EasyExcel.writerSheet(1, "配方明细")
                .head(MaterialImportRow.class).build();
        writer.write(templateDishRows(), sheet1);
        writer.write(templateMaterialRows(), sheet2);
        writer.finish();
    }

    private List<DishImportRow> templateDishRows() {
        List<DishImportRow> rows = new ArrayList<>();
        DishImportRow r = new DishImportRow();
        r.setName("红烧肉");
        r.setCategory("荤");
        r.setRemark("示例菜品");
        rows.add(r);
        return rows;
    }

    private List<MaterialImportRow> templateMaterialRows() {
        List<MaterialImportRow> rows = new ArrayList<>();
        MaterialImportRow r = new MaterialImportRow();
        r.setDishName("红烧肉");
        r.setMaterialName("五花肉");
        r.setQuantity(new BigDecimal("0.5"));
        r.setUnit("kg");
        r.setUnitPrice(new BigDecimal("30"));
        rows.add(r);
        MaterialImportRow r2 = new MaterialImportRow();
        r2.setDishName("红烧肉");
        r2.setMaterialName("冰糖");
        r2.setQuantity(new BigDecimal("0.05"));
        r2.setUnit("kg");
        r2.setUnitPrice(new BigDecimal("10"));
        rows.add(r2);
        return rows;
    }

    /**
     * 导入 .xlsx：解析两个 Sheet，按菜品名称聚合配方并计算价格
     */
    @Transactional(rollbackFor = Exception.class)
    public ImportResultVO importExcel(MultipartFile file) throws IOException {
        List<DishImportRow> dishRows = new ArrayList<>();
        List<MaterialImportRow> materialRows = new ArrayList<>();

        EasyExcel.read(file.getInputStream())
                .sheet(0)
                .head(DishImportRow.class)
                .registerReadListener(new com.alibaba.excel.read.listener.PageReadListener<DishImportRow>(dishRows::addAll))
                .doRead();

        EasyExcel.read(file.getInputStream())
                .sheet(1)
                .head(MaterialImportRow.class)
                .registerReadListener(new com.alibaba.excel.read.listener.PageReadListener<MaterialImportRow>(materialRows::addAll))
                .doRead();

        List<String> fails = new ArrayList<>();
        int success = 0;

        // 基础信息：菜品名称 -> 备注
        Map<String, String> dishRemarkMap = new LinkedHashMap<>();
        Map<String, String> dishCategoryMap = new LinkedHashMap<>();
        for (DishImportRow row : dishRows) {
            if (!StringUtils.hasText(row.getName())) {
                continue;
            }
            dishRemarkMap.put(row.getName().trim(), row.getRemark());
            dishCategoryMap.put(row.getName().trim(), row.getCategory());
        }

        // 配方明细：按菜品名称聚合
        Map<String, List<MaterialImportRow>> materialMap = new LinkedHashMap<>();
        for (MaterialImportRow row : materialRows) {
            if (!StringUtils.hasText(row.getDishName())) {
                fails.add("配方明细行：菜品名称为空，已跳过");
                continue;
            }
            materialMap.computeIfAbsent(row.getDishName().trim(), k -> new ArrayList<>()).add(row);
        }

        // 合并所有菜品名称
        Map<String, Boolean> allDishes = new LinkedHashMap<>();
        for (String name : dishRemarkMap.keySet()) {
            allDishes.putIfAbsent(name, Boolean.TRUE);
        }
        for (String name : materialMap.keySet()) {
            allDishes.putIfAbsent(name, Boolean.TRUE);
        }

        for (String dishName : allDishes.keySet()) {
            try {
                String category = dishCategoryMap.getOrDefault(dishName, "荤");
                if (DishCategory.fromLabel(category) == null && DishCategory.fromCode(category) == null) {
                    fails.add("菜品【" + dishName + "】：非法类别 " + category);
                    continue;
                }
                List<MaterialImportRow> materials = materialMap.getOrDefault(dishName, new ArrayList<>());
                if (materials.isEmpty()) {
                    fails.add("菜品【" + dishName + "】：没有配方明细");
                    continue;
                }

                DishDTO dto = new DishDTO();
                dto.setName(dishName);
                dto.setCategory(category);
                dto.setRemark(dishRemarkMap.get(dishName));
                dto.setStatus(1);
                List<DishDTO.MaterialDTO> materialDTOs = new ArrayList<>();
                for (MaterialImportRow m : materials) {
                    if (!StringUtils.hasText(m.getMaterialName()) || m.getQuantity() == null || m.getUnitPrice() == null) {
                        fails.add("菜品【" + dishName + "】：配方明细存在空字段");
                        continue;
                    }
                    DishDTO.MaterialDTO md = new DishDTO.MaterialDTO();
                    md.setMaterialName(m.getMaterialName());
                    md.setQuantity(m.getQuantity());
                    md.setUnit(StringUtils.hasText(m.getUnit()) ? m.getUnit() : "g");
                    md.setUnitPrice(m.getUnitPrice());
                    materialDTOs.add(md);
                }
                if (materialDTOs.isEmpty()) {
                    fails.add("菜品【" + dishName + "】：配方明细无效");
                    continue;
                }
                dto.setMaterials(materialDTOs);
                // 直接落库（复用计算逻辑）
                saveImportedDish(dto);
                success++;
            } catch (Exception e) {
                fails.add("菜品【" + dishName + "】：" + e.getMessage());
            }
        }

        return new ImportResultVO(success, fails.size(), fails);
    }

    private void saveImportedDish(DishDTO dto) {
        // 若名称已存在则覆盖更新
        Dish existing = dishMapper.selectOne(new LambdaQueryWrapper<Dish>().eq(Dish::getName, dto.getName()));
        BigDecimal total = BigDecimal.ZERO;
        for (DishDTO.MaterialDTO m : dto.getMaterials()) {
            total = total.add(m.getQuantity().multiply(m.getUnitPrice()));
        }
        total = total.setScale(2, java.math.RoundingMode.HALF_UP);

        Long dishId;
        if (existing != null) {
            existing.setCategory(dto.getCategory());
            existing.setRemark(dto.getRemark());
            existing.setPrice(total);
            dishMapper.updateById(existing);
            dishId = existing.getId();
            materialMapper.delete(new LambdaQueryWrapper<DishMaterial>().eq(DishMaterial::getDishId, dishId));
        } else {
            Dish dish = new Dish();
            dish.setName(dto.getName());
            dish.setCategory(dto.getCategory());
            dish.setRemark(dto.getRemark());
            dish.setStatus(1);
            dish.setPrice(total);
            dishMapper.insert(dish);
            dishId = dish.getId();
        }

        for (DishDTO.MaterialDTO m : dto.getMaterials()) {
            DishMaterial material = new DishMaterial();
            material.setDishId(dishId);
            material.setMaterialName(m.getMaterialName());
            material.setQuantity(m.getQuantity());
            material.setUnit(m.getUnit());
            material.setUnitPrice(m.getUnitPrice());
            material.setAmount(m.getQuantity().multiply(m.getUnitPrice()).setScale(2, java.math.RoundingMode.HALF_UP));
            materialMapper.insert(material);
        }
    }

    /**
     * 导出单个菜品（含配方）到 Excel
     */
    public void exportDish(Long dishId, HttpServletResponse response) throws IOException {
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw new BusinessException(404, "菜品不存在");
        }
        List<DishMaterial> materials = materialMapper.selectList(
                new LambdaQueryWrapper<DishMaterial>().eq(DishMaterial::getDishId, dishId));

        setExcelResponse(response, dish.getName() + "_配方.xlsx");
        EasyExcel.write(response.getOutputStream())
                .sheet("配方明细")
                .head(DishMaterial.class)
                .doWrite(materials);
    }

    private void setExcelResponse(HttpServletResponse response, String fileName) throws UnsupportedEncodingException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8.name()).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename*=utf-8''" + encoded);
    }
}
