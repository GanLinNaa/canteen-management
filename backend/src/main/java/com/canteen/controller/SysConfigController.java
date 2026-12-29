package com.canteen.controller;

import com.canteen.common.result.Result;
import com.canteen.service.SysConfigService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 系统配置接口
 */
@RestController
@RequestMapping("/api/config")
public class SysConfigController {

    private final SysConfigService sysConfigService;

    public SysConfigController(SysConfigService sysConfigService) {
        this.sysConfigService = sysConfigService;
    }

    @GetMapping("/all")
    public Result<Map<String, String>> all() {
        return Result.success(sysConfigService.getAll());
    }
}
