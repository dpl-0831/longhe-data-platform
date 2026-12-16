package com.agrismart.platform.alert.controller;

import com.agrismart.platform.alert.dto.AlertRuleRequest;
import com.agrismart.platform.alert.service.AlertRuleService;
import com.agrismart.platform.alert.vo.AlertRuleVO;
import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.farm.vo.PageVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 告警规则接口。
 *
 * <p>对应告警规则配置：分页查询、新增、编辑与删除。最终路径为 /api/v1/alerts/rules，
 * 与告警记录的 /v1/alerts/{id} 按字面路径优先匹配。</p>
 */
@RestController
@RequestMapping("/v1/alerts/rules")
public class AlertRuleController {

  private final AlertRuleService ruleService;

  public AlertRuleController(AlertRuleService ruleService) {
    this.ruleService = ruleService;
  }

  /**
   * 规则列表。
   *
   * @param page    页码，默认 1
   * @param size    每页条数，默认 10
   * @param keyword 规则名称关键字，可为空
   * @param enabled 启用开关，可为空
   * @return 规则分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<AlertRuleVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) Boolean enabled) {
    return ApiResponse.success(ruleService.list(page, size, keyword, enabled));
  }

  /**
   * 新增规则。
   *
   * @param request 新增请求
   * @return 新增后的规则
   */
  @PostMapping
  public ApiResponse<AlertRuleVO> create(@Valid @RequestBody AlertRuleRequest request) {
    return ApiResponse.success(ruleService.create(request));
  }

  /**
   * 编辑规则，触发条件整体覆盖。
   *
   * @param id      规则 id
   * @param request 编辑请求
   * @return 编辑后的规则
   */
  @PutMapping("/{id}")
  public ApiResponse<AlertRuleVO> update(@PathVariable long id,
      @Valid @RequestBody AlertRuleRequest request) {
    return ApiResponse.success(ruleService.update(id, request));
  }

  /**
   * 删除规则。
   *
   * @param id 规则 id
   * @return 空数据响应
   */
  @DeleteMapping("/{id}")
  public ApiResponse<Void> delete(@PathVariable long id) {
    ruleService.delete(id);
    return ApiResponse.success(null);
  }
}
