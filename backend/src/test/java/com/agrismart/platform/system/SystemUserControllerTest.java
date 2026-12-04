package com.agrismart.platform.system;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.system.controller.SystemUserController;
import com.agrismart.platform.system.service.SystemUserService;
import com.agrismart.platform.system.vo.ResetPasswordVO;
import com.agrismart.platform.system.vo.UserVO;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 系统用户接口 Web 层单元测试。
 *
 * <p>覆盖新增用户成功、手机号非法、用户名重复（40905）、启停与重置密码。</p>
 */
@WebMvcTest(controllers = SystemUserController.class,
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class SystemUserControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private SystemUserService userService;

  @Test
  @DisplayName("新增用户：HTTP 200，返回用户与角色")
  void createSuccess() throws Exception {
    when(userService.create(any(), any())).thenReturn(new UserVO(
        7, "liuyang", "刘洋", "13355556677", List.of("普通农户"), true,
        "2026-12-03 14:10:00", "2026-12-03 14:10:00"));

    mockMvc.perform(post("/v1/system/users")
            .contentType(JSON)
            .content("""
                {"username":"liuyang","password":"Init@1234","name":"刘洋",
                 "phone":"13355556677","roles":["普通农户"],"enabled":true}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.id").value(7))
        .andExpect(jsonPath("$.data.username").value("liuyang"))
        .andExpect(jsonPath("$.data.roles[0]").value("普通农户"));
  }

  @Test
  @DisplayName("新增用户：手机号非11位，HTTP 422，code=42200")
  void createInvalidPhone() throws Exception {
    mockMvc.perform(post("/v1/system/users")
            .contentType(JSON)
            .content("""
                {"username":"liuyang","password":"Init@1234","name":"刘洋",
                 "phone":"133","roles":["普通农户"],"enabled":true}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("手机号须为11位数字"));
  }

  @Test
  @DisplayName("新增用户：用户名重复，HTTP 409，code=40905")
  void createDuplicateUsername() throws Exception {
    when(userService.create(any(), any()))
        .thenThrow(new BusinessException(ErrorCode.USERNAME_EXISTS));

    mockMvc.perform(post("/v1/system/users")
            .contentType(JSON)
            .content("""
                {"username":"liuyang","password":"Init@1234","name":"刘洋",
                 "phone":"13355556677","roles":["普通农户"],"enabled":true}
                """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40905));
  }

  @Test
  @DisplayName("用户启停：HTTP 200，返回 enabled=false")
  void updateStatusSuccess() throws Exception {
    when(userService.updateStatus(anyLong(), any(), any())).thenReturn(new UserVO(
        7, "liuyang", "刘洋", "13355556677", List.of("普通农户"), false,
        "2026-12-03 14:10:00", "2026-12-03 15:00:00"));

    mockMvc.perform(put("/v1/system/users/7/status")
            .contentType(JSON)
            .content("{\"enabled\":false}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.enabled").value(false));
  }

  @Test
  @DisplayName("用户启停：缺少 enabled，HTTP 422，code=42200")
  void updateStatusMissingEnabled() throws Exception {
    mockMvc.perform(put("/v1/system/users/7/status")
            .contentType(JSON)
            .content("{}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("启用状态不能为空"));
  }

  @Test
  @DisplayName("重置密码：HTTP 200，返回临时密码")
  void resetPasswordSuccess() throws Exception {
    when(userService.resetPassword(anyLong(), any()))
        .thenReturn(new ResetPasswordVO(7, "liuyang", "Agri@123456", true));

    mockMvc.perform(post("/v1/system/users/7/reset-password"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.tempPassword").value("Agri@123456"))
        .andExpect(jsonPath("$.data.forceChange").value(true));
  }
}
