package com.agrismart.platform.system.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.system.dto.RolePermissionsRequest;
import com.agrismart.platform.system.repository.SystemRoleRepository;
import com.agrismart.platform.system.repository.SystemRoleRepository.MenuRow;
import com.agrismart.platform.system.repository.SystemRoleRepository.RoleRow;
import com.agrismart.platform.system.vo.RoleListVO;
import com.agrismart.platform.system.vo.RolePermissionsVO;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 角色与权限业务服务。
 *
 * <p>对应接口设计报告 5.14、5.31：角色固定四类，仅允许调整菜单权限，
 * 不提供新增或删除角色。</p>
 */
@Service
public class SystemRoleService {

  private static final Logger log = LoggerFactory.getLogger(SystemRoleService.class);

  private final SystemRoleRepository roleRepository;
  private final SystemLogService logService;

  public SystemRoleService(SystemRoleRepository roleRepository, SystemLogService logService) {
    this.roleRepository = roleRepository;
    this.logService = logService;
  }

  /**
   * 角色列表。
   *
   * @return 角色列表
   */
  public RoleListVO list() {
    List<RoleListVO.Item> records = roleRepository.findAll().stream()
        .map(row -> new RoleListVO.Item(
            row.id(), row.name(), row.description(), row.memberCount(), row.fixed()))
        .toList();
    log.info("角色列表查询完成 total={}", records.size());
    return new RoleListVO(records);
  }

  /**
   * 保存角色菜单权限。
   *
   * @param id         角色 id
   * @param request    权限请求
   * @param operatorId 操作人 id
   * @return 保存后的权限
   */
  @Transactional
  public RolePermissionsVO savePermissions(long id, RolePermissionsRequest request,
      Long operatorId) {
    RoleRow role = roleRepository.findById(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "角色不存在"));

    LinkedHashSet<String> perms = new LinkedHashSet<>();
    for (String perm : request.perms()) {
      if (perm == null || perm.trim().isEmpty()) {
        throw new BusinessException(ErrorCode.VALIDATION_FAILED, "权限标识不能为空");
      }
      perms.add(perm.trim());
    }

    List<MenuRow> menus = roleRepository.findMenusByPaths(new ArrayList<>(perms));
    if (menus.size() != perms.size()) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "权限标识不存在");
    }
    roleRepository.replaceMenus(id, menus.stream().map(MenuRow::id).toList());

    LocalDateTime now = LocalDateTime.now();
    logService.recordSystem(operatorId,
        "调整角色「" + role.name() + "」菜单权限，共 " + perms.size() + " 项");
    log.info("角色权限保存完成 roleId={} roleName={} perms={}", id, role.name(), perms);
    return new RolePermissionsVO(id, role.name(), new ArrayList<>(perms),
        TimeFormats.dateTime(now));
  }
}
