package com.agrismart.platform.system.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.system.dto.ConfigUpdateRequest;
import com.agrismart.platform.system.repository.SystemConfigRepository;
import com.agrismart.platform.system.repository.SystemConfigRepository.ConfigRow;
import com.agrismart.platform.system.vo.ConfigListVO;
import com.agrismart.platform.system.vo.ConfigVO;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 系统参数业务服务。
 *
 * <p>对应接口设计报告 5.3、5.34：参数键由数据库预置，仅支持查询与修改。</p>
 */
@Service
public class SystemConfigService {

  private static final Logger log = LoggerFactory.getLogger(SystemConfigService.class);

  private final SystemConfigRepository configRepository;
  private final SystemLogService logService;

  public SystemConfigService(SystemConfigRepository configRepository,
      SystemLogService logService) {
    this.configRepository = configRepository;
    this.logService = logService;
  }

  /**
   * 系统参数列表。
   *
   * @param keyword 参数键或说明关键字，可为空
   * @return 参数列表
   */
  public ConfigListVO list(String keyword) {
    List<ConfigVO> records = configRepository.findAll(keyword).stream()
        .map(this::toVO)
        .toList();
    log.info("系统参数查询完成 keyword={} total={}", keyword, records.size());
    return new ConfigListVO(records.size(), records);
  }

  /**
   * 修改系统参数。
   *
   * @param configKey  参数键
   * @param request    修改请求
   * @param operatorId 操作人 id
   * @return 修改后的参数
   */
  public ConfigVO update(String configKey, ConfigUpdateRequest request, Long operatorId) {
    requireConfig(configKey);
    configRepository.update(configKey, request.configValue().trim(), request.description());
    ConfigVO result = toVO(requireConfig(configKey));
    logService.recordSystem(operatorId, "修改系统参数「" + configKey + "」");
    log.info("系统参数修改完成 configKey={} configValue={}", configKey, request.configValue());
    return result;
  }

  private ConfigRow requireConfig(String configKey) {
    return configRepository.findByKey(configKey)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "系统参数不存在"));
  }

  private ConfigVO toVO(ConfigRow row) {
    return new ConfigVO(
        row.configKey(),
        row.configValue(),
        row.description(),
        TimeFormats.dateTime(row.updatedAt())
    );
  }
}
