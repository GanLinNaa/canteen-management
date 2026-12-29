package com.canteen.task;

import com.canteen.service.SysConfigService;
import com.canteen.service.WeekMenuService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 每周自动生成食谱的定时任务
 * 触发时间从 sys_config 的 auto_generate_cron 动态读取，
 * 兜底逻辑：每 10 分钟检查一次 cron 是否命中（避免 cron 改动需重启）。
 */
@Slf4j
@Component
public class WeekMenuGenerateTask {

    private final WeekMenuService weekMenuService;
    private final SysConfigService sysConfigService;

    public WeekMenuGenerateTask(WeekMenuService weekMenuService, SysConfigService sysConfigService) {
        this.weekMenuService = weekMenuService;
        this.sysConfigService = sysConfigService;
    }

    /**
     * 每 10 分钟检查一次，若 cron 命中则生成下一周食谱
     */
    @Scheduled(cron = "0 0/10 * * * ?")
    public void autoGenerateIfMatched() {
        String cron = sysConfigService.getValue("auto_generate_cron", "0 0 23 ? * SUN");
        try {
            CronExpression expression = CronExpression.parse(cron);
            LocalDate now = LocalDate.now();
            // 判断当前时间是否在 cron 的命中点（简化：判断下一触发点与当前时间差 < 10 分钟）
            java.time.LocalDateTime next = expression.next(java.time.LocalDateTime.now());
            if (next != null && java.time.Duration.between(java.time.LocalDateTime.now(), next).toMinutes() < 10) {
                log.info("命中自动生成时间，开始生成下一周食谱，cron={}", cron);
                com.canteen.vo.GenerateResultVO result = weekMenuService.generate(WeekMenuService.currentWeekStart().plusWeeks(1));
                log.info("自动生成完成，共 {} 条，警告 {} 条", result.getTotalCount(), result.getWarnings().size());
            }
        } catch (Exception e) {
            log.error("自动生成食谱失败，cron={}", cron, e);
        }
    }
}
