package com.agrismart.platform.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agrismart.platform.auth.dto.ChangePasswordRequest;
import com.agrismart.platform.auth.dto.UpdateProfileRequest;
import com.agrismart.platform.auth.mapper.UserRepository;
import com.agrismart.platform.auth.mapper.UserRepository.ProfileRow;
import com.agrismart.platform.auth.security.JwtTokenProvider;
import com.agrismart.platform.auth.service.AuthProfileService;
import com.agrismart.platform.auth.vo.AvatarVO;
import com.agrismart.platform.auth.vo.PasswordChangeVO;
import com.agrismart.platform.auth.vo.ProfileUpdateVO;
import com.agrismart.platform.auth.vo.ProfileVO;
import com.agrismart.platform.common.auth.TokenBlacklistService;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 个人资料业务服务单元测试。
 *
 * <p>覆盖资料查询、资料更新、原密码校验、改密后令牌失效与头像格式/大小校验。</p>
 */
@ExtendWith(MockitoExtension.class)
class AuthProfileServiceTest {

  private static final String SECRET = "agrismart-platform-jwt-secret-key-2026-please-change";

  @Mock
  private UserRepository userRepository;

  @TempDir
  Path uploadDir;

  private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
  private final TokenBlacklistService tokenBlacklistService = new TokenBlacklistService();
  private final JwtTokenProvider jwtTokenProvider = new JwtTokenProvider(SECRET, 120);

  private AuthProfileService authProfileService;

  @BeforeEach
  void setUp() {
    authProfileService = new AuthProfileService(userRepository, passwordEncoder,
        tokenBlacklistService, jwtTokenProvider, uploadDir.toString(),
        "http://localhost:8080/api/");
  }

  @Test
  @DisplayName("查询资料：用户不存在返回 40401")
  void profileNotFound() {
    when(userRepository.findProfileById(9L)).thenReturn(Optional.empty());

    BusinessException exception = assertThrows(BusinessException.class,
        () -> authProfileService.profile(9L));
    assertEquals(ErrorCode.RESOURCE_NOT_FOUND, exception.getErrorCode());
  }

  @Test
  @DisplayName("查询资料：返回昵称、联系方式与最近登录时间")
  void profileSuccess() {
    when(userRepository.findProfileById(3L)).thenReturn(Optional.of(profileRow()));
    when(userRepository.findLastLogin(3L))
        .thenReturn(Optional.of(LocalDateTime.of(2026, 12, 4, 9, 30, 0)));

    ProfileVO profile = authProfileService.profile(3L);

    assertEquals("zhangsan", profile.username());
    assertEquals("张三", profile.nickname());
    assertEquals("farmer", profile.role());
    assertEquals("13800000003", profile.phone());
    assertEquals("2026-12-04 09:30:00", profile.lastLogin());
  }

  @Test
  @DisplayName("更新资料：写回昵称、手机号、邮箱、部门与简介")
  void updateProfileSuccess() {
    when(userRepository.findProfileById(3L)).thenReturn(Optional.of(profileRow()));

    ProfileUpdateVO result = authProfileService.updateProfile(3L,
        new UpdateProfileRequest("张三丰", "13900000003", "zs@example.com", "种植部", "负责1号大棚"));

    assertEquals("张三丰", result.nickname());
    assertEquals("种植部", result.dept());
    verify(userRepository).updateProfile(3L, "张三丰", "13900000003", "zs@example.com",
        "种植部", "负责1号大棚");
  }

  @Test
  @DisplayName("修改密码：原密码错误返回 42200")
  void changePasswordWrongOld() {
    when(userRepository.findProfileById(3L)).thenReturn(Optional.of(profileRow()));
    when(userRepository.findPasswordHash(3L))
        .thenReturn(Optional.of(passwordEncoder.encode("old123")));

    BusinessException exception = assertThrows(BusinessException.class,
        () -> authProfileService.changePassword(3L,
            new ChangePasswordRequest("wrong123", "new123456"), "token"));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
    assertEquals("原密码不正确", exception.getMessage());
    verify(userRepository, never()).updatePassword(anyLong(), anyString());
  }

  @Test
  @DisplayName("修改密码：成功后当前令牌立即失效")
  void changePasswordSuccess() {
    when(userRepository.findProfileById(3L)).thenReturn(Optional.of(profileRow()));
    when(userRepository.findPasswordHash(3L))
        .thenReturn(Optional.of(passwordEncoder.encode("old123")));
    String token = jwtTokenProvider.createToken(3L, "zhangsan", "farmer");

    PasswordChangeVO result = authProfileService.changePassword(3L,
        new ChangePasswordRequest("old123", "new123456"), token);

    assertTrue(result.forceReLogin());
    assertTrue(tokenBlacklistService.isRevoked(token));
    verify(userRepository).updatePassword(eq(3L), anyString());
  }

  @Test
  @DisplayName("上传头像：格式不支持返回 42200")
  void avatarInvalidType() {
    when(userRepository.findProfileById(3L)).thenReturn(Optional.of(profileRow()));
    MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain",
        "hello".getBytes(StandardCharsets.UTF_8));

    BusinessException exception = assertThrows(BusinessException.class,
        () -> authProfileService.uploadAvatar(3L, file));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
    verify(userRepository, never()).updateAvatar(anyLong(), anyString());
  }

  @Test
  @DisplayName("上传头像：超过 5MB 返回 42200")
  void avatarTooLarge() {
    when(userRepository.findProfileById(3L)).thenReturn(Optional.of(profileRow()));
    byte[] bytes = new byte[5 * 1024 * 1024 + 1];
    MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", bytes);

    BusinessException exception = assertThrows(BusinessException.class,
        () -> authProfileService.uploadAvatar(3L, file));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
  }

  @Test
  @DisplayName("上传头像：保存文件并写回访问地址")
  void avatarSuccess() throws Exception {
    when(userRepository.findProfileById(3L)).thenReturn(Optional.of(profileRow()));
    MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png",
        "png-bytes".getBytes(StandardCharsets.UTF_8));

    AvatarVO result = authProfileService.uploadAvatar(3L, file);

    assertTrue(result.avatarUrl().startsWith("http://localhost:8080/api/uploads/avatar/u3-"));
    assertTrue(result.avatarUrl().endsWith(".png"));
    assertTrue(Files.exists(uploadDir.resolve("avatar")));
    verify(userRepository).updateAvatar(eq(3L), eq(result.avatarUrl()));
    try (var files = Files.list(uploadDir.resolve("avatar"))) {
      assertTrue(files.findAny().isPresent());
    } catch (Exception exception) {
      throw new IllegalStateException(exception);
    }
  }

  @Test
  @DisplayName("退出登录：令牌加入黑名单")
  void logoutRevokesToken() {
    String token = jwtTokenProvider.createToken(3L, "zhangsan", "farmer");

    authProfileService.logout(token);

    assertTrue(tokenBlacklistService.isRevoked(token));
  }

  private ProfileRow profileRow() {
    return new ProfileRow(3L, "zhangsan", "张三", "", "13800000003",
        "zhangsan@example.com", "种植部", "负责1号大棚", "farmer");
  }
}
