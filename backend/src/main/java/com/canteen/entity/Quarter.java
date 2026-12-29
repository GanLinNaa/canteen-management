package com.canteen.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/**
 * 季度实体：一个季度覆盖一段连续的周（起始周 ~ 结束周）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("quarter")
public class Quarter extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 季度名称，如 2027年第一季度 */
    private String name;

    /** 起始周（周一日期） */
    private LocalDate startWeekDate;

    /** 结束周（周一日期） */
    private LocalDate endWeekDate;

    /** 备注 */
    private String remark;
}
