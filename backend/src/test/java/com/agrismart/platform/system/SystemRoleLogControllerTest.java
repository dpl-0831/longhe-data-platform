package com.agrismart.platform.system;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.system.controller.SystemLogController;
import com.agrismart.platform.system.controller.SystemRoleController;
import com.agrismart.platform.system.service.SystemLogService;
import com.agrismart.platform.system.service.SystemRoleService;
import com.agrismart.platform.system.vo.LogListVO;
import com.agrismart.platform.system.vo.RoleListVO;
import com.agrismart.platform.system.vo.RolePermissionsVO;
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
 * 角色与操作日志接口 Web 层单元测试。
 */
@WebMvcTest(controllers = {SystemRoleController.class, SystemLogController.class},
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class SystemRoleLogControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private SystemRoleService roleService;

  @MockBean
  private SystemLogService logService;

  @Test
  @DisplayName("角色列表：HTTP 200，返回四类固定角色")
  void rolesSuccess() throws Exception {
    when(roleService.list()).thenReturn(new RoleListVO(List.of(
        new RoleListVO.Item(1, "超级管理员", "全系统权限", 1, true),
        new RoleListVO.Item(2, "园区主管", "本园区业务管理", 2, true))));

    mockMvc.perform(get("/v1/system/roles"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.records[0].name").value("超级管理员"))
        .andExpect(jsonPath("$.data.records[1].memberCount").value(2))
        .andExpect(jsonPath("$.data.records[1].fixed").value(true));
  }

  @Test
  @DisplayName("角色权限保存：HTTP 200，返回权限列表")
  void savePermissionsSuccess() throws Exception {
    when(roleService.savePermissions(anyLong(), any(), any()))
        .thenReturn(new RolePermissionsVO(2, "园区主管",
            List.of("device", "farm:tasks"), "2026-12-04 09:00:00"));

    mockMvc.perform(put("/v1/system/roles/2/permissions")
            .contentType(JSON)
            .content("{\"perms\":[\"device\",\"farm:tasks\"]}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.roleName").value("园区主管"))
        .andExpect(jsonPath("$.data.perms[1]").value("farm:tasks"));
  }

  @Test
  @DisplayName("角色权限保存：perms 为 null，HTTP 422，code=42200")
  void savePermissionsNull() throws Exception {
    mockMvc.perform(put("/v1/system/roles/2/permissions")
            .contentType(JSON)
            .content("{\"perms\":null}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("权限列表不能为空"));
  }

  @Test
  @DisplayName("操作日志：HTTP 200，返回分页与记录")
  void logsSuccess() throws Exception {
    when(logService.list(1, 10, null, "系统管理", "success", null, null))
        .thenReturn(new LogListVO(1, 1, 10, List.of(new LogListVO.Item(
            1, "超级管理员·陈总", "192.168.1.102", "系统管理",
            "新增用户「李娜」", 326, "2026-12-01 09:42:18", "success"))));

    mockMvc.perform(get("/v1/system/logs")
            .param("module", "系统管理")
            .param("status", "success"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].operator").value("超级管理员·陈总"))
        .andExpect(jsonPath("$.data.records[0].duration").value(326));
  }

  @Test
  @DisplayName("操作日志：status 非法，HTTP 422，code=42200")
  void logsInvalidStatus() throws Exception {
    when(logService.list(anyInt(), anyInt(), any(), any(), any(), any(), any()))
        .thenThrow(new BusinessException(ErrorCode.VALIDATION_FAILED,
            "执行结果仅支持 success/fail"));

    mockMvc.perform(get("/v1/system/logs").param("status", "ok"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200));
  }
}
