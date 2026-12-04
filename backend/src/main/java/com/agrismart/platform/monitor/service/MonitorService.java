package com.agrismart.platform.monitor.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.monitor.dto.PtzRequest;
import com.agrismart.platform.monitor.repository.MonitorRepository;
import com.agrismart.platform.monitor.repository.MonitorRepository.CameraGroupRow;
import com.agrismart.platform.monitor.repository.MonitorRepository.CameraRow;
import com.agrismart.platform.monitor.vo.CameraListVO;
import com.agrismart.platform.monitor.vo.PtzVO;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 摄像头监控业务服务。
 *
 * <p>对应接口设计报告 5.22、5.23：摄像头分组列表与云台控制。
 * 摄像头与分组对外分别使用 c1、g1 形式的编号。</p>
 */
@Service
public class MonitorService {

  private static final Logger log = LoggerFactory.getLogger(MonitorService.class);

  private final MonitorRepository monitorRepository;

  public MonitorService(MonitorRepository monitorRepository) {
    this.monitorRepository = monitorRepository;
  }

  /**
   * 摄像头列表。
   *
   * @param rawGroupId 分组标识（g1 或数字），可为空
   * @param keyword    名称关键字，可为空
   * @param online     在线状态，可为空
   * @return 摄像头列表
   */
  public CameraListVO list(String rawGroupId, String keyword, Boolean online) {
    Long groupId = parseId(rawGroupId, "g");
    List<CameraListVO.Group> groups = monitorRepository.findGroups().stream()
        .map(this::toGroup)
        .toList();
    List<CameraListVO.Camera> cameras = monitorRepository.findCameras(groupId, keyword, online)
        .stream()
        .map(this::toCamera)
        .toList();
    CameraListVO result = new CameraListVO(
        groups, cameras, monitorRepository.countAll(), monitorRepository.countOnline());
    log.info("摄像头列表查询完成 groupId={} keyword={} online={} cameras={} total={}",
        rawGroupId, keyword, online, cameras.size(), result.total());
    return result;
  }

  /**
   * 云台控制。
   *
   * @param rawCameraId 摄像头标识（c1 或数字）
   * @param request     控制请求
   * @return 执行结果
   */
  public PtzVO ptz(String rawCameraId, PtzRequest request) {
    long cameraId = parseCameraId(rawCameraId);
    CameraRow camera = monitorRepository.findById(cameraId)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "摄像头不存在"));
    if (!camera.online()) {
      throw new BusinessException(ErrorCode.CAMERA_OFFLINE);
    }
    LocalDateTime now = LocalDateTime.now();
    log.info("摄像头云台控制 cameraId={} name={} direction={} speed={}",
        cameraId, camera.name(), request.direction(), request.speed());
    return new PtzVO("c" + cameraId, request.direction(), request.speed(), "success",
        TimeFormats.dateTime(now));
  }

  private CameraListVO.Group toGroup(CameraGroupRow row) {
    return new CameraListVO.Group("g" + row.id(), row.name());
  }

  private CameraListVO.Camera toCamera(CameraRow row) {
    return new CameraListVO.Camera("c" + row.id(), row.name(), row.online(), row.groupName());
  }

  private Long parseId(String raw, String prefix) {
    if (!StringUtils.hasText(raw)) {
      return null;
    }
    String value = raw.trim().toLowerCase(Locale.ROOT);
    if (value.startsWith(prefix)) {
      value = value.substring(prefix.length());
    }
    try {
      return Long.parseLong(value);
    } catch (NumberFormatException exception) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "分组标识格式不正确");
    }
  }

  private long parseCameraId(String raw) {
    if (!StringUtils.hasText(raw)) {
      throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "摄像头不存在");
    }
    String value = raw.trim().toLowerCase(Locale.ROOT);
    if (value.startsWith("c")) {
      value = value.substring(1);
    }
    try {
      return Long.parseLong(value);
    } catch (NumberFormatException exception) {
      throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "摄像头不存在");
    }
  }
}
