package com.agrismart.platform.system.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.system.dto.ThirdPartyRequest;
import com.agrismart.platform.system.repository.ThirdPartyRepository;
import com.agrismart.platform.system.repository.ThirdPartyRepository.ThirdPartyRow;
import com.agrismart.platform.system.vo.ThirdPartyListVO;
import com.agrismart.platform.system.vo.ThirdPartyTestVO;
import com.agrismart.platform.system.vo.ThirdPartyVO;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 第三方配置业务服务。
 *
 * <p>对应接口设计报告 5.17、5.35：配置保存与测试连接。appSecret 仅保存时
 * 传入，查询统一返回脱敏值；测试连接在演示环境模拟返回延迟。</p>
 */
@Service
public class ThirdPartyService {

  private static final Logger log = LoggerFactory.getLogger(ThirdPartyService.class);

  private static final SecureRandom RANDOM = new SecureRandom();

  private final ThirdPartyRepository thirdPartyRepository;
  private final SystemLogService logService;

  public ThirdPartyService(ThirdPartyRepository thirdPartyRepository,
      SystemLogService logService) {
    this.thirdPartyRepository = thirdPartyRepository;
    this.logService = logService;
  }

  /**
   * 第三方配置列表。
   *
   * @param keyword 名称关键字，可为空
   * @param type    配置类型，可为空
   * @return 配置列表
   */
  public ThirdPartyListVO list(String keyword, String type) {
    List<ThirdPartyVO> records = thirdPartyRepository.findAll(keyword, type).stream()
        .map(this::toVO)
        .toList();
    log.info("第三方配置查询完成 keyword={} type={} total={}", keyword, type, records.size());
    return new ThirdPartyListVO(records.size(), records);
  }

  /**
   * 保存第三方配置。
   *
   * @param id         配置 id
   * @param request    配置请求
   * @param operatorId 操作人 id
   * @return 保存后的配置
   */
  public ThirdPartyVO update(long id, ThirdPartyRequest request, Long operatorId) {
    ThirdPartyRow existing = requireConfig(id);
    String appSecret = org.springframework.util.StringUtils.hasText(request.appSecret())
        ? request.appSecret().trim()
        : existing.appSecret();
    boolean enabled = request.enabled() == null ? existing.enabled() : request.enabled();

    thirdPartyRepository.update(id, request.name().trim(), request.type().trim(),
        request.endpoint(), request.appKey(), appSecret, enabled);
    ThirdPartyVO result = toVO(requireConfig(id));
    logService.recordSystem(operatorId, "保存第三方配置「" + result.name() + "」");
    log.info("第三方配置保存完成 id={} name={} type={} enabled={}",
        id, result.name(), result.type(), enabled);
    return result;
  }

  /**
   * 测试连接（演示环境模拟成功并返回延迟）。
   *
   * @param id 配置 id
   * @return 测试结果
   */
  public ThirdPartyTestVO test(long id) {
    ThirdPartyRow config = requireConfig(id);
    long latency = 80 + RANDOM.nextInt(181);
    boolean success = config.enabled();
    String message = success ? "连接成功" : "配置未启用，无法连接";
    log.info("第三方配置测试连接 id={} name={} success={} latency={}ms",
        id, config.name(), success, latency);
    return new ThirdPartyTestVO(id, success, latency, message,
        TimeFormats.dateTime(LocalDateTime.now()));
  }

  private ThirdPartyRow requireConfig(long id) {
    return thirdPartyRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "第三方配置不存在"));
  }

  private ThirdPartyVO toVO(ThirdPartyRow row) {
    return new ThirdPartyVO(
        row.id(),
        row.name(),
        row.type(),
        row.appKey(),
        mask(row.appSecret()),
        row.baseUrl(),
        row.enabled(),
        TimeFormats.dateTime(row.updatedAt())
    );
  }

  private String mask(String secret) {
    if (secret == null || secret.isEmpty()) {
      return "";
    }
    if (secret.length() <= 8) {
      return "****";
    }
    return secret.substring(0, 4) + "********" + secret.substring(secret.length() - 4);
  }
}
