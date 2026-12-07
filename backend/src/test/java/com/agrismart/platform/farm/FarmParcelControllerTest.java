package com.agrismart.platform.farm;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.farm.controller.FarmParcelController;
import com.agrismart.platform.farm.service.FarmParcelService;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.farm.vo.ParcelVO;
import java.math.BigDecimal;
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
 * 地块管理接口 Web 层单元测试。
 */
@WebMvcTest(controllers = FarmParcelController.class,
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class FarmParcelControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private FarmParcelService parcelService;

  @Test
  @DisplayName("地块列表：HTTP 200，返回分页与记录")
  void listSuccess() throws Exception {
    ParcelVO parcel = new ParcelVO(1L, "DK-001", "一号温室大棚", 1L, "示范一号园区",
        "园区A区·东侧", new BigDecimal("12.50"), "壤土", "番茄", "2026-03-01", "2026-07-31",
        "planting", 3L, "张大山", "");
    when(parcelService.list(1, 10, null, null, null))
        .thenReturn(new PageVO<>(1, 1, 10, List.of(parcel)));

    mockMvc.perform(get("/v1/farm/parcels"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.total").value(1))
        .andExpect(jsonPath("$.data.records[0].code").value("DK-001"))
        .andExpect(jsonPath("$.data.records[0].status").value("planting"));
  }

  @Test
  @DisplayName("新增地块：编号重复，HTTP 409，code=40908")
  void createDuplicateCode() throws Exception {
    when(parcelService.create(any()))
        .thenThrow(new BusinessException(ErrorCode.DATA_DUPLICATED, "地块编号已存在"));

    mockMvc.perform(post("/v1/farm/parcels")
            .contentType(JSON)
            .content("""
                {"code":"DK-001","name":"重复编号地块","parkId":1,"area":10}
                """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40908))
        .andExpect(jsonPath("$.message").value("地块编号已存在"));
  }

  @Test
  @DisplayName("新增地块：面积必须大于0，HTTP 422，code=42200")
  void createInvalidArea() throws Exception {
    mockMvc.perform(post("/v1/farm/parcels")
            .contentType(JSON)
            .content("""
                {"name":"零面积地块","parkId":1,"area":0}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("面积必须大于0"));
  }

  @Test
  @DisplayName("地块详情：不存在，HTTP 404，code=40401")
  void detailNotFound() throws Exception {
    when(parcelService.detail(99L))
        .thenThrow(new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "地块不存在"));

    mockMvc.perform(get("/v1/farm/parcels/99"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(40401));
  }
}
