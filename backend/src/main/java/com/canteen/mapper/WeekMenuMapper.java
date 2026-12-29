package com.canteen.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.canteen.entity.WeekMenu;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;

/**
 * 周食谱 Mapper
 */
@Mapper
public interface WeekMenuMapper extends BaseMapper<WeekMenu> {

    /**
     * 物理删除某周全部食谱明细（重新生成时使用，避免逻辑删除残留脏数据）
     */
    @Delete("DELETE FROM week_menu WHERE week_start_date = #{weekStartDate}")
    int deleteByWeekPhysical(@Param("weekStartDate") LocalDate weekStartDate);

    /**
     * 物理删除单条明细（手动删除格子时使用）
     */
    @Delete("DELETE FROM week_menu WHERE id = #{id}")
    int deleteByIdPhysical(@Param("id") Long id);

    /**
     * 批量修改某周所有明细的状态（发布 / 撤回发布）
     */
    @Update("UPDATE week_menu SET status = #{status}, update_time = NOW() "
            + "WHERE week_start_date = #{weekStartDate} AND deleted = 0")
    int updateStatusByWeek(@Param("weekStartDate") LocalDate weekStartDate, @Param("status") String status);
}
