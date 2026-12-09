package com.agrismart.platform.alert;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.alert.controller.AlertController;
import com.agrismart.platform.alert.controller.AlertRuleController;
import com.agrismart.platform.alert.service.AlertRuleService;
import com.agrismart.platform.alert.service.AlertService;
import com.agrismart.platform.alert.vo.AlertRuleVO;
import com.agrismart.platform.alert.vo.AlertStatsVO;
import com.agrismart.platform.alert.vo.AlertStepVO;
import com.agrismart.platform.alert.vo.AlertVO;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.farm.vo.PageVO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 告警消息中心接口 Web 层单元测试。
 *
 * <p>覆盖告警列表、统计路由（不与 /{id} 冲突）、详情时间线、派单参数校验、
 * 已归档流转拒绝，以及告警规则的字面路径优先匹配与删除保护。</p>
 */
@WebMvcTest(controllers = {AlertController.class, AlertRuleController.class},
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class AlertControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private AlertService alertService;

  @MockBean
  private AlertRuleService ruleService;

  @Test
  @DisplayName("告警列表：HTTP 200，返回分页与记录")
  void listSuccess() throws Exception {
    when(alertService.list(1, 10, null, null, null, null, null))
        .thenReturn(new PageVO<>(14, 1, 10, List.of(sampleAlert("unhandled", List.of()))));

    mockMvc.perform(get("/v1/alerts"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.total").value(14))
        .andExpect(jsonPath("$.data.records[0].code").value("AL-20261209-01"))
        .andExpect(jsonPath("$.data.records[0].level").value("urgent"))
        .andExpect(jsonPath("$.data.records[0].steps").isEmpty());
  }

  @Test
  @DisplayName("告警统计：字面路径 /stats 不被 /{id} 吞并")
  void statsRoutePriority() throws Exception {
    when(alertService.stats()).thenReturn(new AlertStatsVO(
        14, 3, 2, 4, 5, 2, Map.of("urgent", 5L, "serious", 4L, "info", 5L)));

    mockMvc.perform(get("/v1/alerts/stats"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.total").value(14))
        .andExpect(jsonPath("$.data.unhandled").value(3))
        .andExpect(jsonPath("$.data.today").value(2))
        .andExpect(jsonPath("$.data.byLevel.urgent").value(5));
  }

  @Test
  @DisplayName("告警详情：HTTP 200，返回处理时间线并标记已读")
  void detailWithSteps() throws Exception {
    List<AlertStepVO> steps = List.of(
        new AlertStepVO(1, "系统自动检测到环境超限", "2026-12-09 08:00", true),
        new AlertStepVO(2, "等待 王管理 处理反馈", null, false));
    when(alertService.detail(5L))
        .thenReturn(sampleAlert("dispatched", steps));

    mockMvc.perform(get("/v1/alerts/5"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.id").value(5))
        .andExpect(jsonPath("$.data.read").value(true))
        .andExpect(jsonPath("$.data.steps.length()").value(2))
        .andExpect(jsonPath("$.data.steps[0].done").value(true))
        .andExpect(jsonPath("$.data.steps[1].time").doesNotExist());
  }

  @Test
  @DisplayName("认领告警：读取当前登录用户，HTTP 200")
  void claimSuccess() throws Exception {
    when(alertService.claim(1L, 5L))
        .thenReturn(sampleAlert("processing", List.of()));

    mockMvc.perform(post("/v1/alerts/1/claim")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 5L))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.status").value("processing"));
  }

  @Test
  @DisplayName("派单告警：处理人为空，HTTP 422，code=42200")
  void assignMissingAssignee() throws Exception {
    mockMvc.perform(post("/v1/alerts/5/assign")
            .contentType(JSON)
            .content("{\"opinion\":\"请尽快处理\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("处理人不能为空"));
  }

  @Test
  @DisplayName("处理告警：处理意见为空，HTTP 422，code=42200")
  void handleMissingOpinion() throws Exception {
    mockMvc.perform(post("/v1/alerts/5/handle")
            .contentType(JSON)
            .content("{\"opinion\":\"\",\"result\":\"已解决\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("处理意见不能为空"));
  }

  @Test
  @DisplayName("归档告警：已归档不可再流转，HTTP 409，code=40907")
  void archiveAlreadyArchived() throws Exception {
    when(alertService.archive(anyLong(), any()))
        .thenThrow(new BusinessException(ErrorCode.TASK_STATUS_INVALID,
            "告警已归档，不能再流转"));

    mockMvc.perform(post("/v1/alerts/8/archive")
            .contentType(JSON)
            .content("{\"result\":\"已解决\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40907))
        .andExpect(jsonPath("$.message").value("告警已归档，不能再流转"));
  }

  @Test
  @DisplayName("告警详情：不存在，HTTP 404，code=40401")
  void detailNotFound() throws Exception {
    when(alertService.detail(99L))
        .thenThrow(new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "告警不存在"));

    mockMvc.perform(get("/v1/alerts/99"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(40401));
  }

  @Test
  @DisplayName("规则列表：字面路径 /rules 不被 /{id} 吞并")
  void ruleListRoutePriority() throws Exception {
    AlertRuleVO rule = new AlertRuleVO(1, "温度上限告警", "serious", "AND", true,
        List.of(new AlertRuleVO.Condition(1, "温度", ">=", 35, "℃")));
    when(ruleService.list(1, 10, null, null))
        .thenReturn(new PageVO<>(6, 1, 10, List.of(rule)));

    mockMvc.perform(get("/v1/alerts/rules"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.records[0].name").value("温度上限告警"))
        .andExpect(jsonPath("$.data.records[0].conditions[0].metric").value("温度"))
        .andExpect(jsonPath("$.data.records[0].conditions[0].value").value(35));
  }

  @Test
  @DisplayName("新增规则：等级非法，HTTP 422，code=42200")
  void ruleInvalidLevel() throws Exception {
    mockMvc.perform(post("/v1/alerts/rules")
            .contentType(JSON)
            .content("""
                {"name":"测试规则","level":"high","logic":"AND",
                 "conditions":[{"metric":"温度","op":">=","value":35,"unit":"℃"}]}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("告警等级仅支持 info/serious/urgent"));
  }

  @Test
  @DisplayName("新增规则：触发条件为空，HTTP 422，code=42200")
  void ruleEmptyConditions() throws Exception {
    mockMvc.perform(post("/v1/alerts/rules")
            .contentType(JSON)
            .content("{\"name\":\"测试规则\",\"level\":\"info\",\"logic\":\"OR\",\"conditions\":[]}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("触发条件不能为空"));
  }

  @Test
  @DisplayName("删除规则：已被告警引用，HTTP 409，code=40906")
  void ruleDeleteInUse() throws Exception {
    org.mockito.Mockito.doThrow(new BusinessException(ErrorCode.ROLE_IN_USE,
            "该规则已被告警记录引用，禁止删除"))
        .when(ruleService).delete(1L);

    mockMvc.perform(delete("/v1/alerts/rules/1"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40906));
  }

  @Test
  @DisplayName("新增规则：名称重复，HTTP 409，code=40908")
  void ruleDuplicateName() throws Exception {
    when(ruleService.create(any()))
        .thenThrow(new BusinessException(ErrorCode.DATA_DUPLICATED, "规则名称已存在"));

    mockMvc.perform(post("/v1/alerts/rules")
            .contentType(JSON)
            .content("""
                {"name":"温度上限告警","level":"serious","logic":"AND",
                 "conditions":[{"metric":"温度","op":">=","value":35,"unit":"℃"}]}
                """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40908));
  }

  /**
   * 构造测试用告警记录。
   */
  private AlertVO sampleAlert(String status, List<AlertStepVO> steps) {
    return new AlertVO(5L, "AL-20261209-01", "urgent", "环境超限",
        "番茄棚温度超限", "棚内温度 38.5℃ 超过阈值 35℃", "温度传感器-01", "一号温室大棚",
        "2026-12-09 08:00", status, true, "", "", "", "38.5℃", "温度上限告警", steps);
  }
}
