package com.agrismart.platform.iot;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.iot.controller.IotRepairController;
import com.agrismart.platform.iot.service.IotRepairService;
import com.agrismart.platform.iot.vo.RepairAssignVO;
import com.agrismart.platform.iot.vo.RepairCompleteVO;
import com.agrismart.platform.iot.vo.RepairListVO;
import com.agrismart.platform.iot.vo.RepairVerifyVO;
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
 * 维修工单接口 Web 层单元测试。
 *
 * <p>覆盖工单列表、派单、接单、完工照片校验与验收参数校验。</p>
 */
@WebMvcTest(controllers = IotRepairController.class,
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class IotRepairControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private IotRepairService repairService;

  @Test
  @DisplayName("维修工单列表：HTTP 200，返回工单记录")
  void listSuccess() throws Exception {
    when(repairService.list(1, 10, null, null, null)).thenReturn(new RepairListVO(1, 1, 10,
        List.of(new RepairListVO.Item(1, "RO-20261201-001", "DEV-1005", "光照传感器",
            "数据中断", "一般", "pending", "园区主管·王管理", "2026-12-01 08:40", null))));

    mockMvc.perform(get("/v1/iot/repairs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].status").value("pending"))
        .andExpect(jsonPath("$.data.records[0].assignee").doesNotExist());
  }

  @Test
  @DisplayName("派单：HTTP 200，返回维修人与派单时间")
  void assignSuccess() throws Exception {
    when(repairService.assign(anyLong(), any()))
        .thenReturn(new RepairAssignVO(1, "RO-20261201-001", "assigned", "李伟",
            "2026-12-04 09:00:00"));

    mockMvc.perform(post("/v1/iot/repairs/1/assign")
            .contentType(JSON)
            .content("{\"assignee\":\"李伟\",\"remark\":\"请今天内上门处理\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("assigned"))
        .andExpect(jsonPath("$.data.assignee").value("李伟"));
  }

  @Test
  @DisplayName("接单：HTTP 200，读取当前登录用户 id")
  void acceptSuccess() throws Exception {
    when(repairService.accept(1L, 5L))
        .thenReturn(new com.agrismart.platform.iot.vo.RepairAcceptVO(
            1L, "repairing", "2026-12-04 09:10:00"));

    mockMvc.perform(post("/v1/iot/repairs/1/accept")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 5L))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("repairing"));
  }

  @Test
  @DisplayName("完工：照片为空，HTTP 422，code=42200")
  void completeEmptyPhotos() throws Exception {
    mockMvc.perform(post("/v1/iot/repairs/3/complete")
            .contentType(JSON)
            .content("""
                {"photos":[],"faultReason":"接线松动","repairDesc":"重新压接","hours":1.0}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("完工照片不能为空"));
  }

  @Test
  @DisplayName("完工：照片超过3张，HTTP 422，code=42200")
  void completeTooManyPhotos() throws Exception {
    mockMvc.perform(post("/v1/iot/repairs/3/complete")
            .contentType(JSON)
            .content("""
                {"photos":["a.jpg","b.jpg","c.jpg","d.jpg"],
                 "faultReason":"接线松动","repairDesc":"重新压接","hours":1.0}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("完工照片须为1-3张"));
  }

  @Test
  @DisplayName("完工：成功提交进入待验收，HTTP 200")
  void completeSuccess() throws Exception {
    when(repairService.complete(anyLong(), any(), any()))
        .thenReturn(new RepairCompleteVO(3, "待验收", "2026-12-04 09:20:00"));

    mockMvc.perform(post("/v1/iot/repairs/3/complete")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 5L)
            .contentType(JSON)
            .content("""
                {"photos":["https://cdn.agrismart.cn/repair/003.jpg"],
                 "faultReason":"接线松动","repairDesc":"重新压接并防水","hours":1.0}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("待验收"));
  }

  @Test
  @DisplayName("完工：非被派单人提交，HTTP 403，code=40300")
  void completeNotAssignee() throws Exception {
    when(repairService.complete(anyLong(), any(), any()))
        .thenThrow(new BusinessException(ErrorCode.FORBIDDEN, "仅被派单人可提交完工"));

    mockMvc.perform(post("/v1/iot/repairs/3/complete")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 9L)
            .contentType(JSON)
            .content("""
                {"photos":["https://cdn.agrismart.cn/repair/003.jpg"],
                 "faultReason":"接线松动","repairDesc":"重新压接并防水","hours":1.0}
                """))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.code").value(40300));
  }

  @Test
  @DisplayName("验收：result 非 pass/reject，HTTP 422，code=42200")
  void verifyInvalidResult() throws Exception {
    mockMvc.perform(post("/v1/iot/repairs/4/verify")
            .contentType(JSON)
            .content("{\"result\":\"ok\",\"remark\":\"x\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("验收结果仅支持 pass 或 reject"));
  }

  @Test
  @DisplayName("验收：状态不允许，HTTP 409，code=40907")
  void verifyStatusInvalid() throws Exception {
    when(repairService.verify(anyLong(), any(), any()))
        .thenThrow(new BusinessException(ErrorCode.TASK_STATUS_INVALID, "当前工单状态不允许验收"));

    mockMvc.perform(post("/v1/iot/repairs/4/verify")
            .contentType(JSON)
            .content("{\"result\":\"pass\",\"remark\":\"现场照片与描述一致\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40907));
  }

  @Test
  @DisplayName("验收：HTTP 200，返回 verified 与验收人")
  void verifySuccess() throws Exception {
    when(repairService.verify(anyLong(), any(), any()))
        .thenReturn(new RepairVerifyVO(4, "verified", "园区主管·王管理",
            "2026-12-04 09:30:00"));

    mockMvc.perform(post("/v1/iot/repairs/4/verify")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 2L)
            .contentType(JSON)
            .content("{\"result\":\"pass\",\"remark\":\"现场照片与描述一致\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("verified"))
        .andExpect(jsonPath("$.data.verifiedBy").value("园区主管·王管理"));
  }
}
