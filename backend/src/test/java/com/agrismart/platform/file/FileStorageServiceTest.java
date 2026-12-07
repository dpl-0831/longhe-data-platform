package com.agrismart.platform.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.file.repository.FileRepository;
import com.agrismart.platform.file.service.FileStorageService;
import com.agrismart.platform.file.vo.FileVO;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

/**
 * 业务文件存储服务单元测试。
 *
 * <p>覆盖业务类型、格式、大小校验，正常保存，以及按 id 查询。</p>
 */
@ExtendWith(MockitoExtension.class)
class FileStorageServiceTest {

  @Mock
  private FileRepository fileRepository;

  @TempDir
  Path uploadDir;

  private FileStorageService fileStorageService;

  @BeforeEach
  void setUp() {
    fileStorageService = new FileStorageService(fileRepository, uploadDir.toString(),
        "http://localhost:8080/api/");
  }

  @Test
  @DisplayName("上传：业务类型非法返回 42200")
  void invalidBizType() {
    MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[] {1});

    BusinessException exception = assertThrows(BusinessException.class,
        () -> fileStorageService.upload("unknown", file, 3L));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
    verify(fileRepository, never()).insert(anyString(), anyString(), anyLong(), anyString(),
        anyString(), anyLong());
  }

  @Test
  @DisplayName("上传：不支持的格式返回 42200")
  void invalidFileType() {
    MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain",
        "hello".getBytes(StandardCharsets.UTF_8));

    BusinessException exception = assertThrows(BusinessException.class,
        () -> fileStorageService.upload("task", file, 3L));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
  }

  @Test
  @DisplayName("上传：超过 10MB 返回 42200")
  void fileTooLarge() {
    byte[] bytes = new byte[10 * 1024 * 1024 + 1];
    MockMultipartFile file = new MockMultipartFile("file", "big.pdf", "application/pdf", bytes);

    BusinessException exception = assertThrows(BusinessException.class,
        () -> fileStorageService.upload("lab", file, 3L));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
  }

  @Test
  @DisplayName("上传：保存文件并写入元数据")
  void uploadSuccess() throws Exception {
    when(fileRepository.insert(anyString(), anyString(), anyLong(), anyString(), anyString(),
        eq(3L))).thenReturn(9L);
    MockMultipartFile file = new MockMultipartFile("file", "report.pdf", "application/pdf",
        "pdf-bytes".getBytes(StandardCharsets.UTF_8));

    FileVO result = fileStorageService.upload("lab", file, 3L);

    assertEquals(9L, result.id());
    assertEquals("report.pdf", result.name());
    assertEquals("lab", result.bizType());
    assertTrue(result.url().startsWith("http://localhost:8080/api/uploads/lab/"));
    assertTrue(result.url().endsWith(".pdf"));
    try (var files = Files.list(uploadDir.resolve("lab"))) {
      assertTrue(files.findAny().isPresent());
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  @Test
  @DisplayName("查询文件：不存在返回 40401")
  void detailNotFound() {
    when(fileRepository.findById(99L)).thenReturn(Optional.empty());

    BusinessException exception = assertThrows(BusinessException.class,
        () -> fileStorageService.detail(99L));
    assertEquals(ErrorCode.RESOURCE_NOT_FOUND, exception.getErrorCode());
  }
}
