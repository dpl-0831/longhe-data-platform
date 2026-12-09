package com.agrismart.platform.trace;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.trace.controller.TraceBatchController;
import com.agrismart.platform.trace.controller.TracePublicController;
import com.agrismart.platform.trace.service.TracePublicService;
import com.agrismart.platform.trace.service.TraceService;
import com.agrismart.platform.trace.vo.BatchDetailVO;
import com.agrismart.platform.trace.vo.BatchVO;
import com.agrismart.platform.trace.vo.LabTestVO;
import com.agrismart.platform.trace.vo.PublicTraceVO;
import com.agrismart.platform.trace.vo.TraceCodeVO;
import com.agrismart.platform.trace.vo.TraceRecordVO;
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
 * 质量安全溯源接口 Web 层单元测试。
 *
 * <p>覆盖批次列表、登记（含批次号重复 40902 与参数校验 42200）、批次详情，
 * 以及免登录公开扫码接口的正常返回与无效码 40402。</p>
 */
@WebMvcTest(controllers = {TraceBatchController.class, TracePublicController.class},
    properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class TraceBatchControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private TraceService traceService;

  @MockBean
  private TracePublicService tracePublicService;

  @Test
  @DisplayName("批次列表：HTTP 200，返回分页与记录")
  void listSuccess() throws Exception {
    when(traceService.list(1, 10, null, null, null))
        .thenReturn(new PageVO<>(3, 1, 10, List.of(sampleBatch())));

    mockMvc.perform(get("/v1/trace/batches"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.total").value(3))
        .andExpect(jsonPath("$.data.records[0].batchNo").value("PC-20261201-001"))
        .andExpect(jsonPath("$.data.records[0].labStatus").value("tested"))
        .andExpect(jsonPath("$.data.records[0].yieldAmount").value(1200.0));
  }

  @Test
  @DisplayName("登记批次：批次号重复，HTTP 409，code=40902")
  void createDuplicateBatchNo() throws Exception {
    when(traceService.create(any()))
        .thenThrow(new BusinessException(ErrorCode.TRACE_CODE_DUPLICATED,
            "批次号已存在：PC-20261201-001"));

    mockMvc.perform(post("/v1/trace/batches")
            .contentType(JSON)
            .content("""
                {"batchNo":"PC-20261201-001","parcelId":1,"crop":"番茄",
                 "harvestDate":"2026-12-01","yieldAmount":1200,"grade":"特级"}
                """))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.code").value(40902))
        .andExpect(jsonPath("$.message").value("批次号已存在：PC-20261201-001"));
  }

  @Test
  @DisplayName("登记批次：作物为空，HTTP 422，code=42200")
  void createMissingCrop() throws Exception {
    mockMvc.perform(post("/v1/trace/batches")
            .contentType(JSON)
            .content("""
                {"parcelId":1,"harvestDate":"2026-12-01","yieldAmount":1200}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("作物不能为空"));
  }

  @Test
  @DisplayName("登记批次：产量为 0，HTTP 422，code=42200")
  void createZeroYield() throws Exception {
    mockMvc.perform(post("/v1/trace/batches")
            .contentType(JSON)
            .content("""
                {"parcelId":1,"crop":"番茄","harvestDate":"2026-12-01","yieldAmount":0}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("产量必须大于 0"));
  }

  @Test
  @DisplayName("批次详情：路径含中划线的批次号正常匹配")
  void detailWithHyphenBatchNo() throws Exception {
    when(traceService.detail("PC-20261201-001")).thenReturn(new BatchDetailVO(
        sampleBatch(),
        List.of(new LabTestVO(1, "农残检测", "合格", "0.01", "≤0.5", "市质检中心",
            "2026-12-02")),
        List.of(new TraceRecordVO(1, "2026-10-01", "定植")),
        List.of(new TraceCodeVO(1, "PC-20261201-001-0001", "2026-12-01 10:30:00", 6)),
        List.of("生长记录", "农残检测")));

    mockMvc.perform(get("/v1/trace/batches/PC-20261201-001"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.batch.batchNo").value("PC-20261201-001"))
        .andExpect(jsonPath("$.data.labTests[0].result").value("合格"))
        .andExpect(jsonPath("$.data.codes[0].code").value("PC-20261201-001-0001"))
        .andExpect(jsonPath("$.data.showItems.length()").value(2));
  }

  @Test
  @DisplayName("批次详情：不存在，HTTP 404，code=40401")
  void detailNotFound() throws Exception {
    when(traceService.detail("PC-99991231-001"))
        .thenThrow(new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "采收批次不存在"));

    mockMvc.perform(get("/v1/trace/batches/PC-99991231-001"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(40401));
  }

  @Test
  @DisplayName("公开扫码：免登录前缀正常返回溯源信息")
  void publicScanSuccess() throws Exception {
    when(tracePublicService.h5("PC-20261201-001-0001")).thenReturn(new PublicTraceVO(
        "PC-20261201-001", "番茄", "一号温室大棚", "示范一号园区", "2026-12-01", "特级",
        List.of(new TraceRecordVO(1, "2026-10-01", "定植")),
        List.of(new PublicTraceVO.EnvItem("空气温度", "26.5℃")),
        new LabTestVO(1, "农残检测", "合格", "0.01", "≤0.5", "市质检中心", "2026-12-02"),
        7));

    mockMvc.perform(get("/v1/public/trace/PC-20261201-001-0001"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.batchNo").value("PC-20261201-001"))
        .andExpect(jsonPath("$.data.park").value("示范一号园区"))
        .andExpect(jsonPath("$.data.env[0].label").value("空气温度"))
        .andExpect(jsonPath("$.data.lab.result").value("合格"))
        .andExpect(jsonPath("$.data.scanCount").value(7));
  }

  @Test
  @DisplayName("公开扫码：无效溯源码，HTTP 404，code=40402")
  void publicScanInvalidCode() throws Exception {
    when(tracePublicService.h5("BAD-CODE"))
        .thenThrow(new BusinessException(ErrorCode.TRACE_CODE_INVALID,
            "溯源码不存在或已失效"));

    mockMvc.perform(get("/v1/public/trace/BAD-CODE"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(40402))
        .andExpect(jsonPath("$.message").value("溯源码不存在或已失效"));
  }

  /**
   * 构造测试用批次记录。
   */
  private BatchVO sampleBatch() {
    return new BatchVO(1L, "PC-20261201-001", 1L, "一号温室大棚", "番茄", "2026-12-01",
        1200.0, "特级", "tested", true, 6, "2026-12-01 10:00:00");
  }
}
