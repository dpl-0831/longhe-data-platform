package com.agrismart.platform.iot.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.iot.dto.DeviceCommandRequest;
import com.agrismart.platform.iot.repository.IotCommandRepository;
import com.agrismart.platform.iot.repository.IotCommandRepository.CommandRow;
import com.agrismart.platform.iot.repository.IotDeviceRepository;
import com.agrismart.platform.iot.repository.IotDeviceRepository.DeviceRow;
import com.agrismart.platform.iot.vo.CommandCreateVO;
import com.agrismart.platform.iot.vo.CommandListVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 设备控制指令业务服务。
 *
 * <p>对应接口设计报告 5.2、5.30：远程控制指令下发与指令记录查询。
 * 演示环境不接入 MQTT，指令落库后直接标记为设备已应答（acked），
 * 返回执行结果“成功”；同一 Idempotency-Key 重复提交返回首次结果。</p>
 */
@Service
public class IotCommandService {

  private static final Logger log = LoggerFactory.getLogger(IotCommandService.class);

  private static final Set<String> ACTIONS = Set.of("start", "stop", "restart");
  private static final DateTimeFormatter CODE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

  private final IotCommandRepository commandRepository;
  private final IotDeviceRepository deviceRepository;
  private final ObjectMapper objectMapper;

  public IotCommandService(IotCommandRepository commandRepository,
      IotDeviceRepository deviceRepository, ObjectMapper objectMapper) {
    this.commandRepository = commandRepository;
    this.deviceRepository = deviceRepository;
    this.objectMapper = objectMapper;
  }

  /**
   * 下发控制指令。
   *
   * @param deviceCode     设备编号
   * @param request        控制请求
   * @param userId         当前登录用户 id
   * @param idempotencyKey 幂等键，可为空
   * @return 指令执行结果
   */
  public CommandCreateVO create(String deviceCode, DeviceCommandRequest request, Long userId,
      String idempotencyKey) {
    String action = request.action().trim().toLowerCase(Locale.ROOT);
    if (!ACTIONS.contains(action)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "控制指令仅支持 start/stop/restart");
    }
    DeviceRow device = deviceRepository.findByCode(deviceCode)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "设备不存在"));

    if (StringUtils.hasText(idempotencyKey)) {
      CommandRow existing = commandRepository.findByRequestId(idempotencyKey.trim()).orElse(null);
      if (existing != null) {
        log.info("控制指令幂等命中 requestId={} commandId={}", idempotencyKey, existing.id());
        return toCreateVO(existing);
      }
    }

    long operatorId = userId == null ? 0L : userId;
    String operatorName = userId == null ? "系统"
        : commandRepository.findUserName(userId).orElse("系统");
    LocalDateTime now = LocalDateTime.now();
    String paramsJson = buildParams(request.reason(), "web");
    String requestId = StringUtils.hasText(idempotencyKey) ? idempotencyKey.trim() : null;

    long commandId = commandRepository.insert(device.id(), action, paramsJson, "acked",
        operatorId, requestId, now, now, now);
    log.info("设备远程控制下发 commandId={} device={} action={} operatorId={} result=success",
        commandId, device.code(), action, operatorId);

    return new CommandCreateVO(
        commandId,
        commandCode(commandId, now),
        device.code(),
        device.name(),
        action,
        actionName(action),
        "手动",
        operatorName,
        "成功",
        TimeFormats.dateTime(now),
        request.reason()
    );
  }

  /**
   * 控制指令记录。
   *
   * @param page       页码
   * @param size       每页条数
   * @param deviceCode 设备编号，可为空
   * @param result     执行结果，可为空
   * @param keyword    关键字，可为空
   * @param startDate  开始日期，可为空
   * @param endDate    结束日期，可为空
   * @return 指令列表
   */
  public CommandListVO list(int page, int size, String deviceCode, String result, String keyword,
      LocalDate startDate, LocalDate endDate) {
    List<String> statuses = resolveResultStatuses(result);
    LocalDateTime start = startDate == null ? null : startDate.atStartOfDay();
    LocalDateTime end = endDate == null ? null : endDate.plusDays(1).atStartOfDay();
    if (start != null && end != null && !start.isBefore(end)) {
      throw new BusinessException(ErrorCode.EXPORT_PARAM_INVALID, "开始日期不能晚于结束日期");
    }

    long total = commandRepository.count(deviceCode, statuses, keyword, start, end);
    List<CommandListVO.Item> records = commandRepository
        .findPage(deviceCode, statuses, keyword, start, end, (page - 1) * size, size)
        .stream()
        .map(this::toListItem)
        .toList();
    log.info("控制指令记录查询完成 page={} size={} deviceId={} result={} total={}",
        page, size, deviceCode, result, total);
    return new CommandListVO(total, page, size, records);
  }

  private CommandListVO.Item toListItem(CommandRow row) {
    JsonNode params = parseParams(row.params());
    return new CommandListVO.Item(
        row.id(),
        row.deviceCode(),
        row.deviceName(),
        row.command(),
        nullToEmpty(row.operatorName()),
        text(params, "source", "web"),
        resultText(row.status()),
        TimeFormats.dateTime(row.createdAt()),
        text(params, "reason", null)
    );
  }

  private CommandCreateVO toCreateVO(CommandRow row) {
    JsonNode params = parseParams(row.params());
    return new CommandCreateVO(
        row.id(),
        commandCode(row.id(), row.createdAt()),
        row.deviceCode(),
        row.deviceName(),
        row.command(),
        actionName(row.command()),
        "手动",
        nullToEmpty(row.operatorName()),
        resultText(row.status()),
        TimeFormats.dateTime(row.createdAt()),
        text(params, "reason", null)
    );
  }

  private List<String> resolveResultStatuses(String result) {
    if (!StringUtils.hasText(result)) {
      return List.of();
    }
    String value = result.trim().toLowerCase(Locale.ROOT);
    return switch (value) {
      case "成功", "success" -> List.of("acked");
      case "失败", "fail", "failed" -> List.of("failed");
      case "超时", "timeout" -> List.of("pending", "sent");
      default -> throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "执行结果仅支持 成功/失败/超时");
    };
  }

  private String resultText(String status) {
    if ("acked".equals(status)) {
      return "成功";
    }
    if ("failed".equals(status)) {
      return "失败";
    }
    return "超时";
  }

  private String actionName(String action) {
    return switch (action) {
      case "start" -> "开启";
      case "stop" -> "关闭";
      case "restart" -> "重启";
      default -> action;
    };
  }

  private String buildParams(String reason, String source) {
    Map<String, Object> params = new HashMap<>();
    if (StringUtils.hasText(reason)) {
      params.put("reason", reason.trim());
    }
    params.put("source", source);
    try {
      return objectMapper.writeValueAsString(params);
    } catch (JsonProcessingException exception) {
      throw new BusinessException(ErrorCode.INTERNAL_ERROR, "指令参数序列化失败");
    }
  }

  private JsonNode parseParams(String json) {
    if (!StringUtils.hasText(json)) {
      return objectMapper.createObjectNode();
    }
    try {
      return objectMapper.readTree(json);
    } catch (JsonProcessingException exception) {
      log.warn("指令参数解析失败，按空参数处理 json={}", json);
      return objectMapper.createObjectNode();
    }
  }

  private String text(JsonNode node, String field, String defaultValue) {
    JsonNode value = node.get(field);
    return value == null || value.isNull() ? defaultValue : value.asText();
  }

  private String commandCode(long id, LocalDateTime createdAt) {
    return "CMD-" + createdAt.format(CODE_DATE) + "-" + String.format("%03d", id);
  }

  private String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
