package com.agrismart.platform.farm;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.farm.controller.FarmPlanController;
import com.agrismart.platform.farm.service.FarmPlanService;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.PlanVO;
import com.agrismart.platform.farm.vo.TaskVO;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 农事计划接口 Web 层单元测试。
 */
@WebMvcTest(controllers = FarmPlanController.class,
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class FarmPlanControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private FarmPlanService planService;

  @Test
  @DisplayName("计划列表：HTTP 200，返回分页与记录")
  void listSuccess() throws Exception {
    PlanVO plan = new PlanVO(2L, "一号棚番茄追肥", "施肥", 1L, "一号温室大棚", "番茄",
        "2026-12-06", 3L, "张大山", "doing", "水溶肥-高钾型", "weekly", "每周一次",
        "2026-12-06 09:00:00");
    when(planService.list(1, 10, null, null, null, null, null))
        .thenReturn(new PageVO<>(1, 1, 10, List.of(plan)));

    mockMvc.perform(get("/v1/farm/plans"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.records[0].name").value("一号棚番茄追肥"))
        .andExpect(jsonPath("$.data.records[0].status").value("doing"));
  }

  @Test
  @DisplayName("计划下达：HTTP 200，返回生成的待接单工单")
  void dispatchSuccess() throws Exception {
    TaskVO task = new TaskVO(5L, "GD-20261207-01", "一号棚番茄追肥", 1L, "一号温室大棚",
        1L, "示范一号园区", null, null, "2026-12-06", "", "pending", "", "每周一次",
        "2026-12-07 08:00:00");
    when(planService.dispatch(2L)).thenReturn(task);

    mockMvc.perform(post("/v1/farm/plans/2/dispatch"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.code").value("GD-20261207-01"))
        .andExpect(jsonPath("$.data.status").value("pending"));
  }

  @Test
  @DisplayName("计划下达：非待执行计划，HTTP 409，code=40907")
  void dispatchConflict() throws Exception {
    when(planService.dispatch(2L))
        .thenThrow(new BusinessException(ErrorCode.TASK_STATUS_INVALID, "仅待执行计划可下达"));

    mockMvc.perform(post("/v1/farm/plans/2/dispatch"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40907))
        .andExpect(jsonPath("$.message").value("仅待执行计划可下达"));
  }
}
