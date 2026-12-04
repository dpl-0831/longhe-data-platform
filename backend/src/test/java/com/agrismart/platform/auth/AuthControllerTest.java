package com.agrismart.platform.auth;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agrismart.platform.auth.controller.AuthController;
import com.agrismart.platform.auth.dto.LoginResponse;
import com.agrismart.platform.auth.dto.LoginUserVO;
import com.agrismart.platform.auth.service.AuthProfileService;
import com.agrismart.platform.auth.service.AuthService;
import com.agrismart.platform.auth.vo.PasswordChangeVO;
import com.agrismart.platform.auth.vo.ProfileUpdateVO;
import com.agrismart.platform.auth.vo.ProfileVO;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 登录接口 Web 层单元测试。
 *
 * <p>覆盖正常登录、参数非法（空值/超长/空格/密码过短）、JSON 格式错误、
 * 用户名或密码错误与账号锁定，以及个人资料、改密、头像与退出登录接口。</p>
 */
@WebMvcTest(controllers = AuthController.class, properties = "agrismart.auth.enabled=false")
@Import(GlobalExceptionHandler.class)
class AuthControllerTest {

  private static final MediaType JSON = MediaType.APPLICATION_JSON;

  @Autowired
  private MockMvc mockMvc;

  @MockBean
  private AuthService authService;

  @MockBean
  private AuthProfileService authProfileService;

  @Test
  @DisplayName("正常登录：HTTP 200，code=0，返回 token 与用户信息")
  void loginSuccess() throws Exception {
    LoginResponse response = new LoginResponse("a.b.c", "Bearer", 7200,
        new LoginUserVO(1L, "admin", "超级管理员·陈总", "", "super_admin", null, null));
    when(authService.login(any())).thenReturn(response);

    mockMvc.perform(post("/v1/auth/login")
            .contentType(JSON)
            .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.message").value("success"))
        .andExpect(jsonPath("$.data.token").value("a.b.c"))
        .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
        .andExpect(jsonPath("$.data.expiresIn").value(7200))
        .andExpect(jsonPath("$.data.user.id").value(1))
        .andExpect(jsonPath("$.data.user.username").value("admin"))
        .andExpect(jsonPath("$.data.user.nickname").value("超级管理员·陈总"))
        .andExpect(jsonPath("$.data.user.role").value("super_admin"))
        .andExpect(jsonPath("$.timestamp").isNumber());
  }

  @Test
  @DisplayName("参数非法：缺少用户名与密码，HTTP 422，code=42200")
  void loginMissingFields() throws Exception {
    mockMvc.perform(post("/v1/auth/login")
            .contentType(JSON)
            .content("{}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value(containsString("不能为空")));
  }

  @Test
  @DisplayName("参数非法：用户名为空字符串，HTTP 422，code=42200")
  void loginBlankUsername() throws Exception {
    mockMvc.perform(post("/v1/auth/login")
            .contentType(JSON)
            .content("{\"username\":\"\",\"password\":\"admin123\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("用户名不能为空"));
  }

  @Test
  @DisplayName("参数非法：用户名超长，HTTP 422，code=42200")
  void loginUsernameTooLong() throws Exception {
    mockMvc.perform(post("/v1/auth/login")
            .contentType(JSON)
            .content("{\"username\":\"adminadminadmin123\",\"password\":\"admin123\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("用户名长度须为1-15个字符"));
  }

  @Test
  @DisplayName("参数非法：用户名含空格，HTTP 422，code=42200")
  void loginUsernameWithSpace() throws Exception {
    mockMvc.perform(post("/v1/auth/login")
            .contentType(JSON)
            .content("{\"username\":\"ad min\",\"password\":\"admin123\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("用户名不能包含空格"));
  }

  @Test
  @DisplayName("参数非法：密码少于 6 位，HTTP 422，code=42200")
  void loginPasswordTooShort() throws Exception {
    mockMvc.perform(post("/v1/auth/login")
            .contentType(JSON)
            .content("{\"username\":\"admin\",\"password\":\"123\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("密码长度不能少于6位"));
  }

  @Test
  @DisplayName("请求体 JSON 格式错误：HTTP 400，code=40000")
  void loginMalformedJson() throws Exception {
    mockMvc.perform(post("/v1/auth/login")
            .contentType(JSON)
            .content("{\"username\":\"admin\","))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value(40000))
        .andExpect(jsonPath("$.message").value("请求格式错误"));
  }

  @Test
  @DisplayName("用户名或密码错误：HTTP 401，code=40101")
  void loginFailed() throws Exception {
    when(authService.login(any())).thenThrow(new BusinessException(ErrorCode.LOGIN_FAILED));

    mockMvc.perform(post("/v1/auth/login")
            .contentType(JSON)
            .content("{\"username\":\"admin\",\"password\":\"wrong123\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(40101))
        .andExpect(jsonPath("$.message").value("用户名或密码错误"));
  }

  @Test
  @DisplayName("账号锁定：HTTP 423，code=42301")
  void loginLocked() throws Exception {
    when(authService.login(any())).thenThrow(new BusinessException(ErrorCode.ACCOUNT_LOCKED));

    mockMvc.perform(post("/v1/auth/login")
            .contentType(JSON)
            .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
        .andExpect(status().isLocked())
        .andExpect(jsonPath("$.code").value(42301));
  }

  @Test
  @DisplayName("个人资料：HTTP 200，返回昵称与最近登录时间")
  void profileSuccess() throws Exception {
    when(authProfileService.profile(3L)).thenReturn(new ProfileVO(3L, "zhangsan", "张三", "",
        "farmer", "13800000003", "zhangsan@example.com", "种植部", "负责1号大棚",
        "2026-12-04 09:30:00", null, null));

    mockMvc.perform(get("/v1/auth/profile")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0))
        .andExpect(jsonPath("$.data.username").value("zhangsan"))
        .andExpect(jsonPath("$.data.nickname").value("张三"))
        .andExpect(jsonPath("$.data.lastLogin").value("2026-12-04 09:30:00"));
  }

  @Test
  @DisplayName("更新资料：昵称含空格，HTTP 422，code=42200")
  void updateProfileNicknameWithSpace() throws Exception {
    mockMvc.perform(put("/v1/auth/profile")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L)
            .contentType(JSON)
            .content("""
                {"nickname":"张 三","phone":"13800000003","email":"zs@example.com"}
                """))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("昵称不能包含空格"));
  }

  @Test
  @DisplayName("更新资料：HTTP 200，返回更新后的资料")
  void updateProfileSuccess() throws Exception {
    when(authProfileService.updateProfile(anyLong(), any())).thenReturn(
        new ProfileUpdateVO(3L, "张三丰", "13900000003", "zs@example.com", "种植部",
            "负责1号大棚", "2026-12-04 10:00:00"));

    mockMvc.perform(put("/v1/auth/profile")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L)
            .contentType(JSON)
            .content("""
                {"nickname":"张三丰","phone":"13900000003","email":"zs@example.com",
                 "dept":"种植部","intro":"负责1号大棚"}
                """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.data.nickname").value("张三丰"))
        .andExpect(jsonPath("$.data.updatedAt").value("2026-12-04 10:00:00"));
  }

  @Test
  @DisplayName("修改密码：新密码少于 6 位，HTTP 422，code=42200")
  void changePasswordTooShort() throws Exception {
    mockMvc.perform(put("/v1/auth/password")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L)
            .header("Authorization", "Bearer a.b.c")
            .contentType(JSON)
            .content("{\"oldPassword\":\"admin123\",\"newPassword\":\"123\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("新密码长度不能少于6位"));
  }

  @Test
  @DisplayName("修改密码：原密码不正确，HTTP 422，code=42200")
  void changePasswordWrongOld() throws Exception {
    when(authProfileService.changePassword(eq(3L), any(), eq("a.b.c")))
        .thenThrow(new BusinessException(ErrorCode.VALIDATION_FAILED, "原密码不正确"));

    mockMvc.perform(put("/v1/auth/password")
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L)
            .header("Authorization", "Bearer a.b.c")
            .contentType(JSON)
            .content("{\"oldPassword\":\"wrong123\",\"newPassword\":\"new123456\"}"))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200))
        .andExpect(jsonPath("$.message").value("原密码不正确"));
  }

  @Test
  @DisplayName("上传头像：格式不支持，HTTP 422，code=42200")
  void avatarInvalidType() throws Exception {
    when(authProfileService.uploadAvatar(eq(3L), any()))
        .thenThrow(new BusinessException(ErrorCode.VALIDATION_FAILED, "头像仅支持 jpg/png/webp 格式"));
    MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain",
        "hello".getBytes(java.nio.charset.StandardCharsets.UTF_8));

    mockMvc.perform(multipart("/v1/auth/avatar")
            .file(file)
            .requestAttr(AuthInterceptor.ATTR_USER_ID, 3L))
        .andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value(42200));
  }

  @Test
  @DisplayName("退出登录：HTTP 200，令牌加入黑名单")
  void logoutSuccess() throws Exception {
    mockMvc.perform(post("/v1/auth/logout")
            .header("Authorization", "Bearer a.b.c"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.code").value(0));

    verify(authProfileService).logout("a.b.c");
  }
}
