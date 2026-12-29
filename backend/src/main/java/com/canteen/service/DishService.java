package com.canteen.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.canteen.common.constant.DishCategory;
import com.canteen.common.exception.BusinessException;
import com.canteen.common.result.PageResult;
import com.canteen.dto.DishDTO;
import com.canteen.entity.Dish;
import com.canteen.entity.DishMaterial;
import com.canteen.entity.WeekMenu;
import com.canteen.mapper.DishMapper;
import com.canteen.mapper.DishMaterialMapper;
import com.canteen.mapper.WeekMenuMapper;
import com.canteen.vo.DishVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 菜品服务：CRUD + 配方价格计算 + 导入导出
 * 核心规则：每条材料 amount = quantity × unit_price；菜品 price = Σ amount，后端计算并落库。
 */
@Service
public class DishService {

    private final DishMapper dishMapper;
    private final DishMaterialMapper materialMapper;
    private final WeekMenuMapper weekMenuMapper;

    public DishService(DishMapper dishMapper, DishMaterialMapper materialMapper, WeekMenuMapper weekMenuMapper) {
        this.dishMapper = dishMapper;
        this.materialMapper = materialMapper;
        this.weekMenuMapper = weekMenuMapper;
    }

    /**
     * 分页查询（按类别筛选 + 名称模糊搜索）
     */
    public PageResult<DishVO> page(long pageNum, long pageSize, String name, String category) {
        LambdaQueryWrapper<Dish> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(name), Dish::getName, name)
                .eq(StringUtils.hasText(category), Dish::getCategory, category)
                .orderByDesc(Dish::getId);
        Page<Dish> page = dishMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);

        List<DishVO> vos = page.getRecords().stream()
                .map(d -> DishVO.from(d, listMaterials(d.getId())))
                .collect(Collectors.toList());
        return PageResult.of(page.getCurrent(), page.getSize(), page.getTotal(), vos);
    }

    /**
     * 根据 ID 查询详情（含配方）
     */
    public DishVO getById(Long id) {
        Dish dish = dishMapper.selectById(id);
        if (dish == null) {
            throw new BusinessException(404, "菜品不存在");
        }
        return DishVO.from(dish, listMaterials(id));
    }

    /**
     * 新增菜品（含配方），价格由配方自动计算
     */
    @Transactional(rollbackFor = Exception.class)
    public DishVO create(DishDTO dto) {
        validateCategory(dto.getCategory());
        checkNameDuplicate(dto.getName(), null);

        Dish dish = new Dish();
        dish.setName(dto.getName());
        dish.setCategory(dto.getCategory());
        dish.setRemark(dto.getRemark());
        dish.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        dish.setPrice(calculateTotalPrice(dto.getMaterials()));
        dishMapper.insert(dish);

        saveMaterials(dish.getId(), dto.getMaterials());
        return getById(dish.getId());
    }

    /**
     * 编辑菜品（含配方），重新计算价格
     */
    @Transactional(rollbackFor = Exception.class)
    public DishVO update(DishDTO dto) {
        if (dto.getId() == null) {
            throw new BusinessException("菜品 ID 不能为空");
        }
        Dish dish = dishMapper.selectById(dto.getId());
        if (dish == null) {
            throw new BusinessException(404, "菜品不存在");
        }
        validateCategory(dto.getCategory());
        checkNameDuplicate(dto.getName(), dto.getId());

        dish.setName(dto.getName());
        dish.setCategory(dto.getCategory());
        dish.setRemark(dto.getRemark());
        dish.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        dish.setPrice(calculateTotalPrice(dto.getMaterials()));
        dishMapper.updateById(dish);

        // 先删除旧配方，再重新保存（简单可靠）
        materialMapper.delete(new LambdaQueryWrapper<DishMaterial>().eq(DishMaterial::getDishId, dish.getId()));
        saveMaterials(dish.getId(), dto.getMaterials());
        return getById(dish.getId());
    }

    /**
     * 删除菜品（物理删除）；若已被周食谱引用则提示
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Dish dish = dishMapper.selectById(id);
        if (dish == null) {
            throw new BusinessException(404, "菜品不存在");
        }
        Long refCount = weekMenuMapper.selectCount(
                new LambdaQueryWrapper<WeekMenu>().eq(WeekMenu::getDishId, id));
        if (refCount != null && refCount > 0) {
            throw new BusinessException("该菜品已被周食谱引用，无法删除");
        }
        materialMapper.delete(new LambdaQueryWrapper<DishMaterial>().eq(DishMaterial::getDishId, id));
        dishMapper.deleteById(id);
    }

    /**
     * 查询某类别下启用的菜品（用于周食谱手动选择替换）
     */
    public List<Dish> listEnabledByCategory(String category) {
        return dishMapper.selectList(new LambdaQueryWrapper<Dish>()
                .eq(Dish::getCategory, category)
                .eq(Dish::getStatus, 1)
                .orderByDesc(Dish::getId));
    }

    /**
     * 保存配方明细并落库 amount
     */
    private void saveMaterials(Long dishId, List<DishDTO.MaterialDTO> materials) {
        for (DishDTO.MaterialDTO m : materials) {
            DishMaterial material = new DishMaterial();
            material.setDishId(dishId);
            material.setMaterialName(m.getMaterialName());
            material.setQuantity(m.getQuantity());
            material.setUnit(m.getUnit());
            material.setUnitPrice(m.getUnitPrice());
            // amount = quantity × unit_price，保留 2 位小数
            material.setAmount(m.getQuantity().multiply(m.getUnitPrice()).setScale(2, RoundingMode.HALF_UP));
            materialMapper.insert(material);
        }
    }

    /**
     * 计算菜品总价 = 所有材料 amount 之和
     */
    private BigDecimal calculateTotalPrice(List<DishDTO.MaterialDTO> materials) {
        BigDecimal total = BigDecimal.ZERO;
        for (DishDTO.MaterialDTO m : materials) {
            BigDecimal amount = m.getQuantity().multiply(m.getUnitPrice());
            total = total.add(amount);
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 查询某菜品的配方明细
     */
    private List<DishVO.MaterialVO> listMaterials(Long dishId) {
        List<DishMaterial> materials = materialMapper.selectList(
                new LambdaQueryWrapper<DishMaterial>().eq(DishMaterial::getDishId, dishId).orderByAsc(DishMaterial::getId));
        List<DishVO.MaterialVO> vos = new ArrayList<>();
        for (DishMaterial m : materials) {
            DishVO.MaterialVO vo = new DishVO.MaterialVO();
            vo.setId(m.getId());
            vo.setMaterialName(m.getMaterialName());
            vo.setQuantity(m.getQuantity());
            vo.setUnit(m.getUnit());
            vo.setUnitPrice(m.getUnitPrice());
            vo.setAmount(m.getAmount());
            vos.add(vo);
        }
        return vos;
    }

    private void validateCategory(String category) {
        if (DishCategory.fromLabel(category) == null && DishCategory.fromCode(category) == null) {
            throw new BusinessException("非法类别：" + category);
        }
    }

    private void checkNameDuplicate(String name, Long excludeId) {
        LambdaQueryWrapper<Dish> wrapper = new LambdaQueryWrapper<Dish>()
                .eq(Dish::getName, name)
                .ne(excludeId != null, Dish::getId, excludeId);
        Long count = dishMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new BusinessException("菜品名称已存在：" + name);
        }
    }
}
