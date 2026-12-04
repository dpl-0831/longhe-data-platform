package com.agrismart.platform.monitor.vo;

import java.util.List;

/**
 * 摄像头列表响应。
 *
 * <p>对应接口设计报告 5.22：返回摄像头分组、摄像头列表与总量统计。</p>
 */
public record CameraListVO(List<Group> groups, List<Camera> cameras, long total, long onlineCount) {

  /**
   * 摄像头分组。
   *
   * @param id   分组标识（如 g1）
   * @param name 分组名称
   */
  public record Group(String id, String name) {
  }

  /**
   * 摄像头。
   *
   * @param id        摄像头标识（如 c1）
   * @param name      名称
   * @param online    是否在线
   * @param groupName 所属分组名称
   */
  public record Camera(String id, String name, boolean online, String groupName) {
  }
}
