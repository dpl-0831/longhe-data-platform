package com.agrismart.platform.system.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.system.dto.UserCreateRequest;
import com.agrismart.platform.system.dto.UserStatusRequest;
import com.agrismart.platform.system.dto.UserUpdateRequest;
import com.agrismart.platform.system.repository.SystemUserRepository;
import com.agrismart.platform.system.repository.SystemUserRepository.RoleRow;
import com.agrismart.platform.system.repository.SystemUserRepository.UserRow;
import com.agrismart.platform.system.vo.ResetPasswordVO;
import com.agrismart.platform.system.vo.UserListVO;
import com.agrismart.platform.system.vo.UserVO;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 系统用户业务服务。
 *
 * <p>对应接口设计报告 5.13、5.32：用户新增、编辑、启停与重置密码。
 * 用户名唯一，密码使用 BCrypt 哈希存储；角色仅允许四类固定角色。</p>
 */
@Service
public class SystemUserService {

  private static final Logger log = LoggerFactory.getLogger(SystemUserService.class);

  private static final Set<String> ALLOWED_ROLES = Set.of(
      "超级管理员", "园区主管", "普通农户", "监管人员");

  private static final SecureRandom RANDOM = new SecureRandom();

  private final SystemUserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final SystemLogService logService;

  public SystemUserService(SystemUserRepository userRepository, PasswordEncoder passwordEncoder,
      SystemLogService logService) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.logService = logService;
  }

  /**
   * 用户分页查询。
   *
   * @param page    页码
   * @param size    每页条数
   * @param keyword 用户名或姓名关键字，可为空
   * @param status  启用状态，可为空
   * @return 用户列表
   */
  public UserListVO list(int page, int size, String keyword, String status) {
    String resolvedStatus = resolveStatus(status);
    long total = userRepository.count(keyword, resolvedStatus);
    List<UserVO> records = userRepository
        .findPage(keyword, resolvedStatus, (page - 1) * size, size)
        .stream()
        .map(this::toVO)
        .toList();
    log.info("用户列表查询完成 page={} size={} keyword={} status={} total={}",
        page, size, keyword, resolvedStatus, total);
    return new UserListVO(total, page, size, records);
  }

  /**
   * 新增用户。
   *
   * @param request    新增请求
   * @param operatorId 操作人 id
   * @return 新增后的用户信息
   */
  public UserVO create(UserCreateRequest request, Long operatorId) {
    String username = request.username().trim();
    if (userRepository.existsUsername(username)) {
      throw new BusinessException(ErrorCode.USERNAME_EXISTS);
    }
    List<RoleRow> roles = resolveRoles(request.roles());
    boolean enabled = request.enabled() == null || request.enabled();

    long userId = userRepository.insert(username, passwordEncoder.encode(request.password()),
        request.name().trim(), request.phone().trim(), enabled);
    userRepository.replaceRoles(userId, roles.stream().map(RoleRow::id).toList());

    UserVO result = toVO(requireUser(userId));
    logService.recordSystem(operatorId,
        "新增用户「" + result.name() + "」并分配角色「" + String.join("、", result.roles()) + "」");
    log.info("新增用户完成 userId={} username={} roles={}", userId, username, result.roles());
    return result;
  }

  /**
   * 编辑用户。
   *
   * @param id         用户 id
   * @param request    编辑请求
   * @param operatorId 操作人 id
   * @return 编辑后的用户信息
   */
  public UserVO update(long id, UserUpdateRequest request, Long operatorId) {
    UserRow existing = requireUser(id);
    List<RoleRow> roles = resolveRoles(request.roles());
    boolean enabled = request.enabled() == null ? existing.enabled() : request.enabled();

    userRepository.updateInfo(id, request.name().trim(), request.phone().trim(), enabled);
    userRepository.replaceRoles(id, roles.stream().map(RoleRow::id).toList());

    UserVO result = toVO(requireUser(id));
    logService.recordSystem(operatorId,
        "编辑用户「" + result.name() + "」并调整角色为「" + String.join("、", result.roles()) + "」");
    log.info("编辑用户完成 userId={} username={} roles={} enabled={}",
        id, result.username(), result.roles(), enabled);
    return result;
  }

  /**
   * 启用或停用用户。
   *
   * @param id         用户 id
   * @param request    启停请求
   * @param operatorId 操作人 id
   * @return 更新后的用户信息
   */
  public UserVO updateStatus(long id, UserStatusRequest request, Long operatorId) {
    requireUser(id);
    boolean enabled = Boolean.TRUE.equals(request.enabled());
    userRepository.updateEnabled(id, enabled);
    UserVO result = toVO(requireUser(id));
    logService.recordSystem(operatorId,
        (enabled ? "启用" : "停用") + "用户「" + result.name() + "」");
    log.info("用户启停完成 userId={} enabled={}", id, enabled);
    return result;
  }

  /**
   * 重置密码。
   *
   * @param id         用户 id
   * @param operatorId 操作人 id
   * @return 临时密码
   */
  public ResetPasswordVO resetPassword(long id, Long operatorId) {
    UserRow user = requireUser(id);
    String tempPassword = "Agri@" + String.format("%06d", RANDOM.nextInt(1_000_000));
    userRepository.updatePassword(id, passwordEncoder.encode(tempPassword));
    logService.recordSystem(operatorId, "重置用户「" + user.name() + "」密码");
    log.info("重置用户密码完成 userId={} username={}", id, user.username());
    return new ResetPasswordVO(id, user.username(), tempPassword, true);
  }

  private List<RoleRow> resolveRoles(List<String> roleNames) {
    LinkedHashSet<String> names = new LinkedHashSet<>();
    for (String name : roleNames) {
      String value = name == null ? "" : name.trim();
      if (!value.isEmpty()) {
        names.add(value);
      }
    }
    if (names.isEmpty()) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "角色不能为空");
    }
    for (String name : names) {
      if (!ALLOWED_ROLES.contains(name)) {
        throw new BusinessException(ErrorCode.VALIDATION_FAILED,
            "角色仅支持超级管理员、园区主管、普通农户、监管人员");
      }
    }
    List<RoleRow> roles = userRepository.findRolesByNames(new ArrayList<>(names));
    if (roles.size() != names.size()) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "角色不存在");
    }
    return roles;
  }

  private UserRow requireUser(long id) {
    return userRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "用户不存在"));
  }

  private UserVO toVO(UserRow row) {
    List<String> roles = StringUtils.hasText(row.roleNames())
        ? List.of(row.roleNames().split(","))
        : List.of();
    return new UserVO(
        row.id(),
        row.username(),
        row.name(),
        row.phone(),
        roles,
        row.enabled(),
        TimeFormats.dateTime(row.createdAt()),
        TimeFormats.dateTime(row.updatedAt())
    );
  }

  private String resolveStatus(String status) {
    if (!StringUtils.hasText(status)) {
      return null;
    }
    String value = status.trim().toLowerCase(Locale.ROOT);
    if (!"enabled".equals(value) && !"disabled".equals(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "用户状态仅支持 enabled/disabled");
    }
    return value;
  }
}
