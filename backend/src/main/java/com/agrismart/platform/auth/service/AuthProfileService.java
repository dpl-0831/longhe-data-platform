package com.agrismart.platform.auth.service;

import com.agrismart.platform.auth.dto.ChangePasswordRequest;
import com.agrismart.platform.auth.dto.UpdateProfileRequest;
import com.agrismart.platform.auth.mapper.UserRepository;
import com.agrismart.platform.auth.mapper.UserRepository.ProfileRow;
import com.agrismart.platform.auth.security.JwtTokenProvider;
import com.agrismart.platform.auth.vo.AvatarVO;
import com.agrismart.platform.auth.vo.PasswordChangeVO;
import com.agrismart.platform.auth.vo.ProfileUpdateVO;
import com.agrismart.platform.auth.vo.ProfileVO;
import com.agrismart.platform.common.auth.TokenBlacklistService;
import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * 个人资料业务服务。
 *
 * <p>对应接口设计报告 5.5、5.6、5.18、5.19、5.20：查看/更新个人资料、
 * 修改密码、上传头像与退出登录。修改密码与退出登录会将当前令牌加入黑名单，
 * 使旧令牌立即失效。</p>
 */
@Service
public class AuthProfileService {

  private static final Logger log = LoggerFactory.getLogger(AuthProfileService.class);

  /** 头像大小上限：5MB */
  private static final long MAX_AVATAR_SIZE = 5L * 1024 * 1024;

  /** 允许的头像扩展名 */
  private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

  /** 允许的头像 Content-Type */
  private static final Set<String> ALLOWED_CONTENT_TYPES =
      Set.of("image/jpeg", "image/png", "image/webp");

  private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final TokenBlacklistService tokenBlacklistService;
  private final JwtTokenProvider jwtTokenProvider;
  private final String uploadDir;
  private final String uploadBaseUrl;

  public AuthProfileService(UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      TokenBlacklistService tokenBlacklistService,
      JwtTokenProvider jwtTokenProvider,
      @Value("${agrismart.upload.dir:uploads}") String uploadDir,
      @Value("${agrismart.upload.base-url:http://localhost:8080/api}") String uploadBaseUrl) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.tokenBlacklistService = tokenBlacklistService;
    this.jwtTokenProvider = jwtTokenProvider;
    this.uploadDir = uploadDir;
    this.uploadBaseUrl = uploadBaseUrl.endsWith("/")
        ? uploadBaseUrl.substring(0, uploadBaseUrl.length() - 1)
        : uploadBaseUrl;
  }

  /**
   * 查询当前登录用户个人资料。
   *
   * @param userId 当前登录用户 id
   * @return 个人资料
   */
  public ProfileVO profile(Long userId) {
    ProfileRow row = requireUser(userId);
    String lastLogin = userRepository.findLastLogin(row.id())
        .map(TimeFormats::dateTime)
        .orElse(null);
    return new ProfileVO(
        row.id(),
        row.username(),
        nullToEmpty(row.name()),
        nullToEmpty(row.avatar()),
        row.roleCode(),
        nullToEmpty(row.phone()),
        nullToEmpty(row.email()),
        nullToEmpty(row.dept()),
        nullToEmpty(row.intro()),
        lastLogin,
        null,
        null
    );
  }

  /**
   * 更新当前登录用户个人资料。
   *
   * @param userId  当前登录用户 id
   * @param request 更新请求
   * @return 更新结果
   */
  public ProfileUpdateVO updateProfile(Long userId, UpdateProfileRequest request) {
    requireUser(userId);
    String nickname = request.nickname().trim();
    String phone = request.phone().trim();
    String email = request.email().trim();
    String dept = trimToNull(request.dept());
    String intro = trimToNull(request.intro());
    userRepository.updateProfile(userId, nickname, phone, email, dept, intro);

    String updatedAt = TimeFormats.dateTime(LocalDateTime.now());
    log.info("个人资料更新完成 userId={} nickname={}", userId, nickname);
    return new ProfileUpdateVO(userId, nickname, phone, email, dept, intro, updatedAt);
  }

  /**
   * 修改当前登录用户密码，成功后当前令牌立即失效。
   *
   * @param userId    当前登录用户 id
   * @param request   修改密码请求
   * @param rawToken  当前请求携带的原始令牌
   * @return 修改结果
   */
  public PasswordChangeVO changePassword(Long userId, ChangePasswordRequest request,
      String rawToken) {
    requireUser(userId);
    String passwordHash = userRepository.findPasswordHash(userId)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "用户不存在"));
    if (!passwordEncoder.matches(request.oldPassword(), passwordHash)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "原密码不正确");
    }
    userRepository.updatePassword(userId, passwordEncoder.encode(request.newPassword()));
    revoke(rawToken);

    String updatedAt = TimeFormats.dateTime(LocalDateTime.now());
    log.info("修改密码成功 userId={}", userId);
    return new PasswordChangeVO(true, updatedAt);
  }

  /**
   * 上传头像并写回 sys_user.avatar。
   *
   * @param userId 当前登录用户 id
   * @param file   头像文件，仅支持 jpg/jpeg/png/webp 且不超过 5MB
   * @return 头像访问地址
   */
  public AvatarVO uploadAvatar(Long userId, MultipartFile file) {
    requireUser(userId);
    if (file == null || file.isEmpty()) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "头像文件不能为空");
    }
    if (file.getSize() > MAX_AVATAR_SIZE) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "头像大小不能超过5MB");
    }
    String extension = extensionOf(file.getOriginalFilename());
    String contentType = file.getContentType();
    if (!ALLOWED_EXTENSIONS.contains(extension)
        || contentType == null
        || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "头像仅支持 jpg/png/webp 格式");
    }

    String fileName = "u" + userId + "-" + LocalDateTime.now().format(FILE_TIME) + "." + extension;
    Path avatarDir = Paths.get(uploadDir, "avatar").toAbsolutePath().normalize();
    try {
      Files.createDirectories(avatarDir);
      try (InputStream inputStream = file.getInputStream()) {
        Files.copy(inputStream, avatarDir.resolve(fileName),
            StandardCopyOption.REPLACE_EXISTING);
      }
    } catch (IOException exception) {
      log.error("头像保存失败 userId={}", userId, exception);
      throw new BusinessException(ErrorCode.INTERNAL_ERROR, "头像保存失败");
    }

    String avatarUrl = uploadBaseUrl + "/uploads/avatar/" + fileName;
    userRepository.updateAvatar(userId, avatarUrl);
    log.info("头像上传完成 userId={} url={}", userId, avatarUrl);
    return new AvatarVO(avatarUrl);
  }

  /**
   * 退出登录：将当前令牌加入黑名单。
   *
   * @param rawToken 当前请求携带的原始令牌
   */
  public void logout(String rawToken) {
    revoke(rawToken);
    log.info("用户退出登录，令牌已失效");
  }

  private void revoke(String rawToken) {
    if (rawToken == null || rawToken.isBlank()) {
      return;
    }
    tokenBlacklistService.revoke(rawToken, jwtTokenProvider.expirationOf(rawToken));
  }

  private ProfileRow requireUser(Long userId) {
    if (userId == null) {
      throw new BusinessException(ErrorCode.UNAUTHORIZED);
    }
    return userRepository.findProfileById(userId)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "用户不存在"));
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

  private String trimToNull(String value) {
    if (!StringUtils.hasText(value)) {
      return null;
    }
    return value.trim();
  }

  private String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}
