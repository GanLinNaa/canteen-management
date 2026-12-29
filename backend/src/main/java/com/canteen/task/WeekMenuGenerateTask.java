package com.canteen.task;

import com.canteen.service.SysConfigService;
import com.canteen.service.WeekMenuService;
import com.canteen.vo.GenerateResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 每周自动生成食谱的定时任务
 * 触发时间从 sys_config 的 auto_generate_cron 动态读取，
 * 每 10 分钟检查一次「过去 10 分钟窗口内是否命中 cron」，命中则生成下一周食谱。
 */
@Slf4j
@Component
public class WeekMenuGenerateTask {

    private final WeekMenuService weekMenuService;
    private final SysConfigService sysConfigService;

    /** 上次触发时间，避免同一个 cron 触发点在相邻检查窗口内重复执行 */
    private volatile LocalDateTime lastFiredAt;

    public WeekMenuGenerateTask(WeekMenuService weekMenuService, SysConfigService sysConfigService) {
        this.weekMenuService = weekMenuService;
        this.sysConfigService = sysConfigService;
    }

    /**
     * 每 10 分钟检查一次
     */
    @Scheduled(cron = "0 0/10 * * * ?")
    public void autoGenerateIfMatched() {
        String cron = sysConfigService.getValue("auto_generate_cron", "0 0 23 ? * SUN");
        try {
            CronExpression expression = CronExpression.parse(cron);
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime windowStart = now.minusMinutes(10);

            // 查找「过去 10 分钟窗口」内是否有一个触发点（例如 23:00 的检查点可以看到窗口 22:50~23:00 内的 23:00）
            LocalDateTime next = expression.next(windowStart);
            if (next == null || next.isAfter(now)) {
                return;
            }
            // 防抖：同一触发点只执行一次
            if (lastFiredAt != null && lastFiredAt.isAfter(windowStart)) {
                return;
            }
            lastFiredAt = now;

            log.info("命中自动生成时间，开始生成下一周食谱，cron={}，触发点={}", cron, next);
            GenerateResultVO result = weekMenuService.generate(WeekMenuService.currentWeekStart().plusWeeks(1));
            log.info("自动生成完成，共 {} 条，警告 {} 条", result.getTotalCount(),
                    result.getWarnings() == null ? 0 : result.getWarnings().size());
        } catch (Exception e) {
            log.error("自动生成食谱失败，cron={}", cron, e);
        }
    }
}
