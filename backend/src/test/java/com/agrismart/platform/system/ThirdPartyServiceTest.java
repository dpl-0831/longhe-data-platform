package com.agrismart.platform.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agrismart.platform.system.dto.ThirdPartyRequest;
import com.agrismart.platform.system.repository.ThirdPartyRepository;
import com.agrismart.platform.system.repository.ThirdPartyRepository.ThirdPartyRow;
import com.agrismart.platform.system.service.SystemLogService;
import com.agrismart.platform.system.service.ThirdPartyService;
import com.agrismart.platform.system.vo.ThirdPartyTestVO;
import com.agrismart.platform.system.vo.ThirdPartyVO;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 第三方配置业务服务单元测试。
 *
 * <p>覆盖 appSecret 留空时沿用原值、返回值脱敏与未启用配置测试连接失败分支。</p>
 */
@ExtendWith(MockitoExtension.class)
class ThirdPartyServiceTest {

  @Mock
  private ThirdPartyRepository thirdPartyRepository;

  @Mock
  private SystemLogService logService;

  @InjectMocks
  private ThirdPartyService thirdPartyService;

  @Test
  @DisplayName("保存配置：appSecret 留空沿用原值，返回脱敏值")
  void updateKeepsSecretAndMasks() {
    ThirdPartyRow existing = row(1, "amap-secret-2026", true);
    when(thirdPartyRepository.findById(1L))
        .thenReturn(Optional.of(existing), Optional.of(existing));

    ThirdPartyVO result = thirdPartyService.update(1, new ThirdPartyRequest(
        "高德地图", "map", "amap-key-2026", "", "https://restapi.amap.com", true), 1L);

    assertEquals("amap********2026", result.appSecret());
    verify(thirdPartyRepository).update(1L, "高德地图", "map",
        "https://restapi.amap.com", "amap-key-2026", "amap-secret-2026", true);
  }

  @Test
  @DisplayName("测试连接：配置未启用返回失败")
  void testDisabledConfig() {
    when(thirdPartyRepository.findById(4L))
        .thenReturn(Optional.of(row(4, "reg-secret-2026", false)));

    ThirdPartyTestVO result = thirdPartyService.test(4);

    assertFalse(result.success());
    assertTrue(result.message().contains("未启用"));
  }

  @Test
  @DisplayName("测试连接：配置启用返回成功与延迟")
  void testEnabledConfig() {
    when(thirdPartyRepository.findById(1L))
        .thenReturn(Optional.of(row(1, "amap-secret-2026", true)));

    ThirdPartyTestVO result = thirdPartyService.test(1);

    assertTrue(result.success());
    assertTrue(result.latency() >= 80 && result.latency() <= 260);
    assertEquals("连接成功", result.message());
  }

  private ThirdPartyRow row(long id, String secret, boolean enabled) {
    return new ThirdPartyRow(id, "高德地图", "map", "https://restapi.amap.com",
        "amap-key-2026", secret, enabled, LocalDateTime.now());
  }
}
