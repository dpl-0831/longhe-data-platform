package com.agrismart.platform.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.system.dto.UserCreateRequest;
import com.agrismart.platform.system.repository.SystemUserRepository;
import com.agrismart.platform.system.repository.SystemUserRepository.RoleRow;
import com.agrismart.platform.system.repository.SystemUserRepository.UserRow;
import com.agrismart.platform.system.service.SystemLogService;
import com.agrismart.platform.system.service.SystemUserService;
import com.agrismart.platform.system.vo.UserVO;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 系统用户业务服务单元测试。
 *
 * <p>覆盖用户名重复（40905）、非法角色（42200）与新增用户成功分支。</p>
 */
@ExtendWith(MockitoExtension.class)
class SystemUserServiceTest {

  @Mock
  private SystemUserRepository userRepository;

  @Mock
  private PasswordEncoder passwordEncoder;

  @Mock
  private SystemLogService logService;

  @InjectMocks
  private SystemUserService userService;

  @Test
  @DisplayName("新增用户：用户名已存在，返回 40905")
  void createDuplicateUsername() {
    when(userRepository.existsUsername("liuyang")).thenReturn(true);

    BusinessException exception = assertThrows(BusinessException.class,
        () -> userService.create(request("普通农户"), 1L));
    assertEquals(ErrorCode.USERNAME_EXISTS, exception.getErrorCode());
  }

  @Test
  @DisplayName("新增用户：角色不在允许范围，返回 42200")
  void createInvalidRole() {
    when(userRepository.existsUsername("liuyang")).thenReturn(false);

    BusinessException exception = assertThrows(BusinessException.class,
        () -> userService.create(request("管理员"), 1L));
    assertEquals(ErrorCode.VALIDATION_FAILED, exception.getErrorCode());
  }

  @Test
  @DisplayName("新增用户：成功写入 BCrypt 密码与角色")
  void createSuccess() {
    when(userRepository.existsUsername("liuyang")).thenReturn(false);
    when(userRepository.findRolesByNames(anyList()))
        .thenReturn(List.of(new RoleRow(3L, "farmer", "普通农户")));
    when(passwordEncoder.encode("Init@1234")).thenReturn("$2a$10$hash");
    when(userRepository.insert("liuyang", "$2a$10$hash", "刘洋", "13355556677", true))
        .thenReturn(7L);
    LocalDateTime now = LocalDateTime.now();
    when(userRepository.findById(7L)).thenReturn(Optional.of(new UserRow(
        7L, "liuyang", "刘洋", "13355556677", null, null, true, now, now, "普通农户")));

    UserVO result = userService.create(request("普通农户"), 1L);

    assertEquals(7L, result.id());
    assertEquals("liuyang", result.username());
    assertEquals(List.of("普通农户"), result.roles());
    verify(userRepository).replaceRoles(7L, List.of(3L));
    verify(logService).recordSystem(eq(1L), contains("新增用户"));
  }

  private UserCreateRequest request(String role) {
    return new UserCreateRequest("liuyang", "Init@1234", "刘洋",
        "13355556677", List.of(role), true);
  }
}
