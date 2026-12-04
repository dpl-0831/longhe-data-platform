package com.agrismart.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 智慧农业综合管理平台后端启动类。
 *
 * <p>当前阶段优先实现认证与权限模块的登录接口，后续按模块逐步扩展。</p>
 */
@SpringBootApplication
public class AgriSmartApplication {

  public static void main(String[] args) {
    SpringApplication.run(AgriSmartApplication.class, args);
  }
}
