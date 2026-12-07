package com.agrismart.platform.file.repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

/**
 * 业务附件数据访问层。
 *
 * <p>对应 sys_file 表，记录上传文件元数据，供任务打卡、维修、检测报告、
 * 溯源图片等业务按 id 引用。</p>
 */
@Repository
public class FileRepository {

  private final JdbcTemplate jdbcTemplate;

  public FileRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  /**
   * 写入文件元数据。
   *
   * @param name        原始文件名
   * @param url         访问地址
   * @param size        字节数
   * @param contentType MIME 类型
   * @param bizType     业务类型
   * @param uploaderId  上传人 id
   * @return 新增文件 id
   */
  public long insert(String name, String url, long size, String contentType,
      String bizType, Long uploaderId) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      PreparedStatement statement = connection.prepareStatement("""
          INSERT INTO sys_file
              (tenant_id, name, url, size, content_type, biz_type, uploader_id, created_at)
          VALUES ('default', ?, ?, ?, ?, ?, ?, NOW())
          """, Statement.RETURN_GENERATED_KEYS);
      statement.setString(1, name);
      statement.setString(2, url);
      statement.setLong(3, size);
      statement.setString(4, contentType);
      statement.setString(5, bizType);
      if (uploaderId == null) {
        statement.setNull(6, java.sql.Types.BIGINT);
      } else {
        statement.setLong(6, uploaderId);
      }
      return statement;
    }, keyHolder);
    Number key = keyHolder.getKey();
    return key == null ? 0L : key.longValue();
  }

  /**
   * 按 id 查询文件元数据。
   *
   * @param id 文件 id
   * @return 文件信息，不存在时为空
   */
  public Optional<FileRow> findById(long id) {
    List<FileRow> rows = jdbcTemplate.query("""
        SELECT id, name, url, size, content_type, biz_type, created_at
          FROM sys_file
         WHERE id = ?
        """, (resultSet, rowNum) -> new FileRow(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getString("url"),
        resultSet.getLong("size"),
        resultSet.getString("content_type"),
        resultSet.getString("biz_type"),
        resultSet.getTimestamp("created_at")
    ), id);
    return rows.stream().findFirst();
  }

  /**
   * 文件数据行。
   *
   * @param id          文件 id
   * @param name        原始文件名
   * @param url         访问地址
   * @param size        字节数
   * @param contentType MIME 类型
   * @param bizType     业务类型
   * @param createdAt   上传时间
   */
  public record FileRow(
      long id,
      String name,
      String url,
      long size,
      String contentType,
      String bizType,
      Timestamp createdAt
  ) {
  }
}
