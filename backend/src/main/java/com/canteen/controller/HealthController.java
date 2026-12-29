package com.canteen.controller;

import com.canteen.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查接口
 */
@RestController
public class HealthController {

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        Map<String, Object> map = new HashMap<>();
        map.put("status", "UP");
        return Result.success(map);
    }

    @GetMapping("/ready")
    public Result<Map<String, Object>> ready() {
        Map<String, Object> map = new HashMap<>();
        map.put("status", "READY");
        return Result.success(map);
    }
}
