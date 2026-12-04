package com.agrismart.platform.common.config;

import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 上传文件静态资源映射。
 *
 * <p>头像等上传文件保存在 agrismart.upload.dir（默认 uploads）目录，
 * 通过 /uploads/** 对外访问，最终地址为 /api/uploads/**（含应用上下文路径）。</p>
 */
@Configuration
public class UploadWebConfig implements WebMvcConfigurer {

  private final String uploadDir;

  public UploadWebConfig(@Value("${agrismart.upload.dir:uploads}") String uploadDir) {
    this.uploadDir = uploadDir;
  }

  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    String location = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
    if (!location.endsWith("/")) {
      location = location + "/";
    }
    registry.addResourceHandler("/uploads/**").addResourceLocations(location);
  }
}
