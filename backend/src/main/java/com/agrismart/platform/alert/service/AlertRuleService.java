package com.agrismart.platform.alert.service;

import com.agrismart.platform.alert.dto.AlertRuleRequest;
import com.agrismart.platform.alert.repository.AlertRuleRepository;
import com.agrismart.platform.alert.vo.AlertRuleVO;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.farm.vo.PageVO;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 告警规则业务服务。
 *
 * <p>对应告警规则配置：分页查询、新增、编辑与删除。规则名称全局唯一，
 * 已被告警记录引用的规则禁止删除（返回 40906）。</p>
 */
@Service
public class AlertRuleService {

  private static final Logger log = LoggerFactory.getLogger(AlertRuleService.class);

  private final AlertRuleRepository ruleRepository;

  public AlertRuleService(AlertRuleRepository ruleRepository) {
    this.ruleRepository = ruleRepository;
  }

  /**
   * 规则分页列表。
   *
   * @param page    页码
   * @param size    每页条数
   * @param keyword 规则名称关键字，可为空
   * @param enabled 启用开关，可为空
   * @return 分页结果
   */
  public PageVO<AlertRuleVO> list(int page, int size, String keyword, Boolean enabled) {
    long total = ruleRepository.count(keyword, enabled);
    List<AlertRuleVO> records = ruleRepository.find(keyword, enabled, (page - 1) * size, size);
    log.info("告警规则列表查询完成 page={} size={} keyword={} enabled={} total={}",
        page, size, keyword, enabled, total);
    return new PageVO<>(total, page, size, records);
  }

  /**
   * 新增规则。
   *
   * @param request 新增请求
   * @return 新增后的规则
   */
  public AlertRuleVO create(AlertRuleRequest request) {
    String name = request.name().trim();
    if (ruleRepository.existsName(name, null)) {
      throw new BusinessException(ErrorCode.DATA_DUPLICATED, "规则名称已存在");
    }
    long id = ruleRepository.insert(name, request.level(), request.logic(),
        request.enabled() == null || request.enabled(), request.conditions());
    log.info("新增告警规则完成 id={} name={} level={}", id, name, request.level());
    return require(id);
  }

  /**
   * 编辑规则，触发条件整体覆盖。
   *
   * @param id      规则 id
   * @param request 编辑请求
   * @return 编辑后的规则
   */
  public AlertRuleVO update(long id, AlertRuleRequest request) {
    require(id);
    String name = request.name().trim();
    if (ruleRepository.existsName(name, id)) {
      throw new BusinessException(ErrorCode.DATA_DUPLICATED, "规则名称已存在");
    }
    int updated = ruleRepository.update(id, name, request.level(), request.logic(),
        request.enabled() == null || request.enabled(), request.conditions());
    if (updated == 0) {
      throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "告警规则不存在");
    }
    log.info("编辑告警规则完成 id={} name={} level={}", id, name, request.level());
    return require(id);
  }

  /**
   * 删除规则：存在被告警引用时禁止删除。
   *
   * @param id 规则 id
   */
  public void delete(long id) {
    AlertRuleVO rule = require(id);
    if (ruleRepository.countAlerts(id) > 0) {
      throw new BusinessException(ErrorCode.ROLE_IN_USE, "该规则已被告警记录引用，禁止删除");
    }
    ruleRepository.delete(id);
    log.info("删除告警规则完成 id={} name={}", id, rule.name());
  }

  private AlertRuleVO require(long id) {
    return ruleRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "告警规则不存在"));
  }
}
