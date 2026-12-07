package com.agrismart.platform.file;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import com.agrismart.platform.file.controller.FileController;
import com.agrismart.platform.file.service.FileStorageService;
import com.agrismart.platform.file.vo.FileVO;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 业务文件接口 Web 层单元测试。
 */
@WebMvcTest(controllers = FileController.class, properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class FileControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private FileStorageService fileStorageService;

  @Test
  @DisplayName("上传：HTTP 200，返回文件 id 与地址")
  void uploadSuccess() throws Exception {
    when(fileStorageService.upload(eq("task"), any(), eq(3L)))
        .thenReturn(new FileVO(9L, "clockin.png",
            "http://localhost:8080/api/uploads/task/abc.png", 128, "image/png", "task",
            "2026-12-07 10:00:00"));
    MockMultipartFile file = new MockMultipartFile("file", "clockin.png", "image/png",
        "png-bytes".getBytes(StandardCharsets.UTF_8));

    mockMvc.perform(multipart("/v1/files")
            .file(file)
            .param("bizType", "task")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.id").value(9))
        .andExpect(jsonPath("$.data.url").value("http://localhost:8080/api/uploads/task/abc.png"));
  }

  @Test
  @DisplayName("上传：业务类型非法，HTTP 422，code=42200")
  void invalidBizType() throws Exception {
    when(fileStorageService.upload(eq("unknown"), any(), any()))
        .thenThrow(new BusinessException(ErrorCode.VALIDATION_FAILED,
            "业务类型仅支持 task/repair/lab/trace/alert"));
    MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[] {1});

    mockMvc.perform(multipart("/v1/files")
            .file(file)
            .param("bizType", "unknown")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200));
  }

  @Test
  @DisplayName("上传：缺少文件参数，HTTP 422，code=42200")
  void missingFile() throws Exception {
    mockMvc.perform(multipart("/v1/files")
            .param("bizType", "task")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200));
  }
}
