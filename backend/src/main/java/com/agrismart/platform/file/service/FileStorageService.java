package com.agrismart.platform.file.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.file.repository.FileRepository;
import com.agrismart.platform.file.repository.FileRepository.FileRow;
import com.agrismart.platform.file.vo.FileVO;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * 业务文件存储服务。
 *
 * <p>统一处理任务打卡照片、维修照片、检测报告、溯源图片等附件：
 * 校验业务类型、扩展名与 MIME 类型、大小上限（10MB），保存到
 * uploads/{bizType}/ 目录并写入 sys_file，返回可访问地址。</p>
 */
@Service
public class FileStorageService {

  private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

  /** 单文件大小上限：10MB */
  private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

  /** 允许的业务类型 */
  private static final Set<String> ALLOWED_BIZ_TYPES =
      Set.of("task", "repair", "lab", "trace", "alert");

  /** 允许的扩展名 */
  private static final Set<String> ALLOWED_EXTENSIONS =
      Set.of("jpg", "jpeg", "png", "webp", "pdf");

  /** 允许的 MIME 类型 */
  private static final Set<String> ALLOWED_CONTENT_TYPES =
      Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");

  private final FileRepository fileRepository;
  private final String uploadDir;
  private final String uploadBaseUrl;

  public FileStorageService(FileRepository fileRepository,
      @Value("${agrismart.upload.dir:uploads}") String uploadDir,
      @Value("${agrismart.upload.base-url:http://localhost:8080/api}") String uploadBaseUrl) {
    this.fileRepository = fileRepository;
    this.uploadDir = uploadDir;
    this.uploadBaseUrl = uploadBaseUrl.endsWith("/")
        ? uploadBaseUrl.substring(0, uploadBaseUrl.length() - 1)
        : uploadBaseUrl;
  }

  /**
   * 上传业务文件。
   *
   * @param bizType    业务类型：task/repair/lab/trace/alert
   * @param file       文件
   * @param uploaderId 上传人 id
   * @return 文件信息
   */
  public FileVO upload(String bizType, MultipartFile file, Long uploaderId) {
    String type = bizType == null ? "" : bizType.trim().toLowerCase(Locale.ROOT);
    if (!ALLOWED_BIZ_TYPES.contains(type)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "业务类型仅支持 task/repair/lab/trace/alert");
    }
    if (file == null || file.isEmpty()) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "上传文件不能为空");
    }
    if (file.getSize() > MAX_FILE_SIZE) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "上传文件大小不能超过10MB");
    }
    String extension = extensionOf(file.getOriginalFilename());
    String contentType = file.getContentType();
    if (!ALLOWED_EXTENSIONS.contains(extension)
        || contentType == null
        || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "文件仅支持 jpg/png/webp/pdf 格式");
    }

    String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
    Path targetDir = Paths.get(uploadDir, type).toAbsolutePath().normalize();
    try {
      Files.createDirectories(targetDir);
      try (InputStream inputStream = file.getInputStream()) {
        Files.copy(inputStream, targetDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
      }
    } catch (IOException exception) {
      log.error("文件保存失败 bizType={} name={}", type, file.getOriginalFilename(), exception);
      throw new BusinessException(ErrorCode.INTERNAL_ERROR, "文件保存失败");
    }

    String originalName = StringUtils.hasText(file.getOriginalFilename())
        ? file.getOriginalFilename()
        : fileName;
    String url = uploadBaseUrl + "/uploads/" + type + "/" + fileName;
    long id = fileRepository.insert(originalName, url, file.getSize(), contentType, type,
        uploaderId);
    log.info("业务文件上传完成 id={} bizType={} size={} uploaderId={}",
        id, type, file.getSize(), uploaderId);
    return new FileVO(id, originalName, url, file.getSize(), contentType, type,
        TimeFormats.dateTime(java.time.LocalDateTime.now()));
  }

  /**
   * 查询文件元数据。
   *
   * @param id 文件 id
   * @return 文件信息
   */
  public FileVO detail(long id) {
    FileRow row = fileRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "文件不存在"));
    return new FileVO(row.id(), row.name(), row.url(), row.size(), row.contentType(),
        row.bizType(), TimeFormats.dateTime(row.createdAt().toLocalDateTime()));
  }

  private String extensionOf(String fileName) {
    if (!StringUtils.hasText(fileName)) {
      return "";
    }
    int index = fileName.lastIndexOf('.');
    if (index < 0 || index == fileName.length() - 1) {
      return "";
    }
    return fileName.substring(index + 1).toLowerCase(Locale.ROOT);
  }
}
