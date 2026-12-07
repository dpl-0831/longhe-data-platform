package com.agrismart.platform.file.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.file.service.FileStorageService;
import com.agrismart.platform.file.vo.FileVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 业务文件接口。
 *
 * <p>统一上传入口：POST /api/v1/files?bizType=task，字段名 file。
 * 支持 jpg/png/webp/pdf，单文件不超过 10MB。</p>
 */
@RestController
@RequestMapping("/v1/files")
public class FileController {

  private final FileStorageService fileStorageService;

  public FileController(FileStorageService fileStorageService) {
    this.fileStorageService = fileStorageService;
  }

  /**
   * 上传业务文件。
   *
   * @param bizType  业务类型：task/repair/lab/trace/alert
   * @param file     文件（字段名 file）
   * @param uploaderId 当前登录用户 id
   * @return 文件信息
   */
  @PostMapping
  public ApiResponse<FileVO> upload(@RequestParam(value = "bizType", required = false) String bizType,
      @RequestPart("file") MultipartFile file,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long uploaderId) {
    return ApiResponse.success(fileStorageService.upload(bizType, file, uploaderId));
  }

  /**
   * 查询文件元数据。
   *
   * @param id 文件 id
   * @return 文件信息
   */
  @GetMapping("/{id}")
  public ApiResponse<FileVO> detail(@PathVariable long id) {
    return ApiResponse.success(fileStorageService.detail(id));
  }
}
