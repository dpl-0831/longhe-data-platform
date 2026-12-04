package com.agrismart.platform.iot.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.iot.repository.IotDeviceGroupRepository;
import com.agrismart.platform.iot.repository.IotDeviceGroupRepository.GroupDetailRow;
import com.agrismart.platform.iot.repository.IotDeviceGroupRepository.GroupRow;
import com.agrismart.platform.iot.repository.IotDeviceGroupRepository.StrategyRow;
import com.agrismart.platform.iot.vo.DeviceGroupDetailVO;
import com.agrismart.platform.iot.vo.DeviceGroupListVO;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 设备分组与联动策略业务服务。
 *
 * <p>对应接口设计报告 5.11、5.29：分组列表与分组详情（含联动策略）。
 * 分组 id 对外使用 GRP-01 形式，内部映射到 iot_device_group 主键。</p>
 */
@Service
public class IotDeviceGroupService {

  private static final Logger log = LoggerFactory.getLogger(IotDeviceGroupService.class);

  private final IotDeviceGroupRepository groupRepository;

  public IotDeviceGroupService(IotDeviceGroupRepository groupRepository) {
    this.groupRepository = groupRepository;
  }

  /**
   * 分组列表。
   *
   * @param keyword 分组名称关键字，可为空
   * @return 分组列表
   */
  public DeviceGroupListVO list(String keyword) {
    List<GroupRow> rows = groupRepository.findAll(keyword);
    List<DeviceGroupListVO.Item> records = rows.stream()
        .map(row -> new DeviceGroupListVO.Item(
            groupCode(row.id()),
            row.name(),
            row.deviceCount(),
            row.strategyEnabled(),
            TimeFormats.dateTime(row.updatedAt())))
        .toList();
    log.info("设备分组列表查询完成 keyword={} total={}", keyword, records.size());
    return new DeviceGroupListVO(records.size(), records);
  }

  /**
   * 分组详情与联动策略。
   *
   * @param rawId 分组编号（GRP-01 或数字）
   * @return 分组详情
   */
  public DeviceGroupDetailVO detail(String rawId) {
    long id = parseGroupId(rawId);
    GroupDetailRow group = groupRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "设备分组不存在"));
    List<String> deviceIds = groupRepository.findDeviceCodes(id);
    StrategyRow strategyRow = groupRepository.findStrategy(id).orElse(null);

    DeviceGroupDetailVO.Strategy strategy = strategyRow == null ? null
        : new DeviceGroupDetailVO.Strategy(
            String.format("STR-%02d", strategyRow.id()),
            strategyRow.name(),
            metricText(strategyRow.metric()),
            strategyRow.operator(),
            strategyRow.threshold(),
            actionText(strategyRow.command()),
            strategyRow.enabled(),
            TimeFormats.minute(strategyRow.updatedAt()),
            "系统");

    DeviceGroupDetailVO result = new DeviceGroupDetailVO(
        groupCode(group.id()),
        group.name(),
        nullToEmpty(group.park()),
        nullToEmpty(group.greenhouse()),
        deviceIds,
        strategy);
    log.info("设备分组详情查询完成 id={} deviceCount={} strategy={}",
        id, deviceIds.size(), strategy != null);
    return result;
  }

  private long parseGroupId(String rawId) {
    if (!StringUtils.hasText(rawId)) {
      throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "设备分组不存在");
    }
    String value = rawId.trim();
    if (value.toUpperCase(Locale.ROOT).startsWith("GRP-")) {
      value = value.substring(4);
    }
    try {
      return Long.parseLong(value);
    } catch (NumberFormatException exception) {
      throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "设备分组不存在");
    }
  }

  private String groupCode(long id) {
    return String.format("GRP-%02d", id);
  }

  private String metricText(String metric) {
    if (metric == null) {
      return "";
    }
    return switch (metric) {
      case "temperature" -> "空气温度";
      case "humidity" -> "空气湿度";
      case "soilMoisture" -> "土壤湿度";
      case "light" -> "光照";
      case "co2" -> "CO₂浓度";
      default -> metric;
    };
  }

  private String actionText(String command) {
    if (command == null) {
      return "";
    }
    return switch (command) {
      case "open-valve" -> "开启放风机";
      case "close-valve" -> "关闭放风机";
      case "start" -> "启动设备";
      case "stop" -> "关闭设备";
      case "restart" -> "重启设备";
      default -> command;
    };
  }

  private String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
