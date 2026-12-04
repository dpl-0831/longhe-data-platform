package com.agrismart.platform.iot.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.iot.dto.DeviceCreateRequest;
import com.agrismart.platform.iot.dto.DeviceUpdateRequest;
import com.agrismart.platform.iot.repository.IotDeviceRepository;
import com.agrismart.platform.iot.repository.IotDeviceRepository.DeviceRow;
import com.agrismart.platform.iot.repository.IotDeviceRepository.ParcelRow;
import com.agrismart.platform.iot.repository.IotDeviceRepository.SensorRow;
import com.agrismart.platform.iot.vo.DeviceCreateVO;
import com.agrismart.platform.iot.vo.DeviceDetailVO;
import com.agrismart.platform.iot.vo.DeviceListVO;
import com.agrismart.platform.iot.vo.DeviceUpdateVO;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 设备业务服务。
 *
 * <p>对应接口设计报告 5.9、5.10、5.27、5.28：分页查询与状态统计、设备详情
 * 与近 2 小时遥测、MAC 唯一性校验、设备新增/编辑/删除。删除前校验是否
 * 存在未完成维修工单。</p>
 */
@Service
public class IotDeviceService {

  private static final Logger log = LoggerFactory.getLogger(IotDeviceService.class);

  private static final Set<String> DEVICE_STATUSES = Set.of("online", "offline", "fault");
  private static final Set<String> CREATE_TYPES = Set.of("环境传感器", "灌溉设备", "安防设备", "执行设备");
  private static final int RECENT_LIMIT = 12;
  private static final int RECENT_BUCKET_MINUTES = 10;

  private final IotDeviceRepository deviceRepository;

  public IotDeviceService(IotDeviceRepository deviceRepository) {
    this.deviceRepository = deviceRepository;
  }

  /**
   * 设备列表。
   *
   * @param page    页码，从 1 开始
   * @param size    每页条数
   * @param status  状态过滤，可为空
   * @param keyword 名称或 MAC 关键字，可为空
   * @return 设备列表
   */
  public DeviceListVO list(int page, int size, String status, String keyword) {
    String resolvedStatus = resolveStatus(status);
    long total = deviceRepository.countDevices(resolvedStatus, keyword);
    List<DeviceListVO.Item> records = deviceRepository
        .findDevices(resolvedStatus, keyword, (page - 1) * size, size)
        .stream()
        .map(this::toListItem)
        .toList();

    Map<String, Long> counts = deviceRepository.countByStatus();
    DeviceListVO result = new DeviceListVO(
        total,
        page,
        size,
        new DeviceListVO.Stats(
            counts.getOrDefault("online", 0L),
            counts.getOrDefault("offline", 0L),
            counts.getOrDefault("fault", 0L)),
        records);
    log.info("设备列表查询完成 page={} size={} status={} keyword={} total={}",
        page, size, resolvedStatus, keyword, total);
    return result;
  }

  /**
   * 设备详情与遥测。
   *
   * @param code 设备编号
   * @return 设备详情
   */
  public DeviceDetailVO detail(String code) {
    DeviceRow device = requireDevice(code);
    SensorRow latest = deviceRepository.findLatestSensor(device.id()).orElse(null);
    List<DeviceDetailVO.Point> recent = buildRecent(deviceRepository.findRecentSensors(device.id()));

    DeviceDetailVO result = new DeviceDetailVO(
        device.code(),
        device.name(),
        device.mac(),
        device.type(),
        nullToEmpty(device.greenhouse()),
        device.status(),
        TimeFormats.dateTime(device.accessTime()),
        toLatest(latest),
        recent);
    log.info("设备详情查询完成 code={} recent={}", code, recent.size());
    return result;
  }

  /**
   * 新增设备。
   *
   * @param request 新增请求
   * @return 设备编号、初始状态与接入时间
   */
  public DeviceCreateVO create(DeviceCreateRequest request) {
    String name = request.name().trim();
    String mac = request.mac().trim().toUpperCase(Locale.ROOT);
    String type = request.type().trim();
    if (!CREATE_TYPES.contains(type)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "设备类型仅支持：环境传感器/灌溉设备/安防设备/执行设备");
    }
    if (deviceRepository.existsMac(mac, null)) {
      throw new BusinessException(ErrorCode.DEVICE_MAC_EXISTS);
    }
    ParcelRow parcel = requireParcel(request.greenhouse());

    LocalDateTime now = LocalDateTime.now();
    String code = deviceRepository.nextDeviceCode();
    deviceRepository.insertDevice(code, name, mac, type, parcel.id(), parcel.parkId(),
        "offline", now);
    log.info("新增设备完成 code={} name={} mac={} type={} parcelId={}",
        code, name, mac, type, parcel.id());
    return new DeviceCreateVO(code, "offline", TimeFormats.dateTime(now));
  }

  /**
   * 编辑设备。
   *
   * @param code    设备编号
   * @param request 编辑请求
   * @return 保存后的设备信息
   */
  public DeviceUpdateVO update(String code, DeviceUpdateRequest request) {
    requireDevice(code);
    String mac = request.mac().trim().toUpperCase(Locale.ROOT);
    if (deviceRepository.existsMac(mac, code)) {
      throw new BusinessException(ErrorCode.DEVICE_MAC_EXISTS);
    }
    ParcelRow parcel = requireParcel(request.greenhouse());
    String name = request.name().trim();
    String type = request.type().trim();

    int updated = deviceRepository.updateDevice(code, name, mac, type, parcel.id(), parcel.parkId());
    if (updated == 0) {
      throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "设备不存在");
    }
    LocalDateTime now = LocalDateTime.now();
    log.info("编辑设备完成 code={} name={} mac={} parcelId={}", code, name, mac, parcel.id());
    return new DeviceUpdateVO(code, name, type, parcel.name(), mac, TimeFormats.dateTime(now));
  }

  /**
   * 删除设备。
   *
   * @param code 设备编号
   */
  public void delete(String code) {
    DeviceRow device = requireDevice(code);
    long unfinished = deviceRepository.countUnfinishedRepairs(device.id());
    if (unfinished > 0) {
      throw new BusinessException(ErrorCode.TASK_STATUS_INVALID, "存在未完成维修工单，禁止删除设备");
    }
    deviceRepository.deleteByCode(code);
    log.info("删除设备完成 code={} name={}", code, device.name());
  }

  private DeviceListVO.Item toListItem(DeviceRow device) {
    SensorRow latest = deviceRepository.findLatestSensor(device.id()).orElse(null);
    return new DeviceListVO.Item(
        device.code(),
        device.name(),
        device.mac(),
        device.type(),
        nullToEmpty(device.greenhouse()),
        device.status(),
        TimeFormats.dateTime(device.accessTime()),
        toLatest(latest)
    );
  }

  private DeviceListVO.Latest toLatest(SensorRow sensor) {
    if (sensor == null) {
      return null;
    }
    return new DeviceListVO.Latest(
        sensor.temperature(),
        sensor.humidity(),
        TimeFormats.time(sensor.reportedAt()));
  }

  private List<DeviceDetailVO.Point> buildRecent(List<SensorRow> rows) {
    Map<LocalDateTime, SensorRow> buckets = new LinkedHashMap<>();
    for (SensorRow row : rows) {
      LocalDateTime bucket = row.reportedAt()
          .withSecond(0)
          .withNano(0)
          .withMinute(row.reportedAt().getMinute() / RECENT_BUCKET_MINUTES
              * RECENT_BUCKET_MINUTES);
      buckets.put(bucket, row);
    }
    List<DeviceDetailVO.Point> points = new ArrayList<>();
    for (SensorRow row : buckets.values()) {
      points.add(new DeviceDetailVO.Point(
          TimeFormats.clock(row.reportedAt()), row.temperature(), row.humidity()));
    }
    if (points.size() > RECENT_LIMIT) {
      return points.subList(points.size() - RECENT_LIMIT, points.size());
    }
    return points;
  }

  private DeviceRow requireDevice(String code) {
    return deviceRepository.findByCode(code)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "设备不存在"));
  }

  private ParcelRow requireParcel(String greenhouse) {
    return deviceRepository.findParcelByName(greenhouse.trim())
        .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED, "所属大棚不存在"));
  }

  private String resolveStatus(String status) {
    if (!StringUtils.hasText(status)) {
      return null;
    }
    String value = status.trim().toLowerCase(Locale.ROOT);
    if (!DEVICE_STATUSES.contains(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "设备状态仅支持 online/offline/fault");
    }
    return value;
  }

  private String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
