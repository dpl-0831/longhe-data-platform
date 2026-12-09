package com.agrismart.platform.trace.repository;

import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.trace.vo.BatchVO;
import com.agrismart.platform.trace.vo.LabTestVO;
import com.agrismart.platform.trace.vo.PublicTraceVO;
import com.agrismart.platform.trace.vo.TraceCodeVO;
import com.agrismart.platform.trace.vo.TraceConfigVO;
import com.agrismart.platform.trace.vo.TraceRecordVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 质量溯源数据访问层。
 *
 * <p>覆盖 trace_batch、trace_lab_test、trace_record、trace_config、
 * trace_qrcode、trace_snapshot 六张表：批次分页与增改、检测录入、
 * 溯源码生成、展示配置与扫码快照留档。</p>
 */
@Repository
public class TraceRepository {

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static final String BATCH_COLUMNS = """
      SELECT b.id,
             b.batch_no,
             b.parcel_id,
             COALESCE(p.name, '') AS parcel_name,
             b.crop,
             b.harvest_date,
             b.yield_amount,
             COALESCE(b.grade, '') AS grade,
             b.lab_status,
             b.created_at,
             (SELECT COUNT(*) FROM trace_qrcode q WHERE q.batch_id = b.id) AS code_count,
             (SELECT COALESCE(SUM(q.scan_count), 0)
                FROM trace_qrcode q WHERE q.batch_id = b.id) AS scan_count
        FROM trace_batch b
        LEFT JOIN farm_parcel p ON p.id = b.parcel_id
      """;

  private static final RowMapper<BatchVO> BATCH_ROW = (resultSet, rowNum) -> new BatchVO(
      resultSet.getLong("id"),
      resultSet.getString("batch_no"),
      resultSet.getLong("parcel_id"),
      resultSet.getString("parcel_name"),
      resultSet.getString("crop"),
      toDateString(resultSet.getObject("harvest_date", LocalDate.class)),
      resultSet.getDouble("yield_amount"),
      resultSet.getString("grade"),
      resultSet.getString("lab_status"),
      resultSet.getInt("code_count") > 0,
      resultSet.getInt("scan_count"),
      toDateTimeString(resultSet.getTimestamp("created_at"))
  );

  private final JdbcTemplate jdbcTemplate;

  public TraceRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  // ------------------------------------------------------------------ 批次

  /**
   * 统计批次数。
   *
   * @param status   检测状态 tested/untested，可为空
   * @param parcelId 地块 id，可为空
   * @param keyword  批次号/作物关键字，可为空
   * @return 总数
   */
  public long countBatches(String status, Long parcelId, String keyword) {
    StringBuilder sql = new StringBuilder(
        "SELECT COUNT(*) FROM trace_batch b WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendBatchFilters(sql, args, status, parcelId, keyword);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询批次。
   *
   * @param status   检测状态，可为空
   * @param parcelId 地块 id，可为空
   * @param keyword  关键字，可为空
   * @param offset   偏移量
   * @param size     每页条数
   * @return 批次列表
   */
  public List<BatchVO> findBatches(String status, Long parcelId, String keyword, int offset,
      int size) {
    StringBuilder sql = new StringBuilder(BATCH_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendBatchFilters(sql, args, status, parcelId, keyword);
    sql.append(" ORDER BY b.harvest_date DESC, b.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), BATCH_ROW, args.toArray());
  }

  /**
   * 按批次号查询批次。
   *
   * @param batchNo 批次号
   * @return 批次
   */
  public Optional<BatchVO> findBatch(String batchNo) {
    List<BatchVO> rows = jdbcTemplate.query(BATCH_COLUMNS + " WHERE b.batch_no = ?",
        BATCH_ROW, batchNo);
    return rows.stream().findFirst();
  }

  /**
   * 按批次 id 查询批次（扫码链路从溯源码反查批次使用）。
   *
   * @param batchId 批次 id
   * @return 批次
   */
  public Optional<BatchVO> findBatchById(long batchId) {
    List<BatchVO> rows = jdbcTemplate.query(BATCH_COLUMNS + " WHERE b.id = ?",
        BATCH_ROW, batchId);
    return rows.stream().findFirst();
  }

  /**
   * 批次号是否已被占用。
   *
   * @param batchNo 批次号
   * @return 是否存在
   */
  public boolean existsBatchNo(String batchNo) {
    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM trace_batch WHERE batch_no = ?", Long.class, batchNo);
    return count != null && count > 0;
  }

  /**
   * 生成批次号 PC-yyyyMMdd-NNN。
   *
   * @return 批次号
   */
  public String nextBatchNo() {
    String prefix = "PC-" + LocalDate.now()
        .format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE);
    Long max = jdbcTemplate.queryForObject(
        "SELECT COALESCE(MAX(CAST(SUBSTRING(batch_no, 13) AS UNSIGNED)), 0)"
            + " FROM trace_batch WHERE batch_no LIKE ?",
        Long.class, prefix + "-%");
    long next = (max == null ? 0L : max) + 1;
    return String.format("%s-%03d", prefix, next);
  }

  /**
   * 登记批次。
   *
   * @param batchNo     批次号
   * @param parcelId    地块 id
   * @param crop        作物
   * @param harvestDate 采收日期
   * @param yieldAmount 产量
   * @param grade       等级，可为空
   */
  public void insertBatch(String batchNo, long parcelId, String crop, LocalDate harvestDate,
      double yieldAmount, String grade) {
    jdbcTemplate.update("""
        INSERT INTO trace_batch
            (tenant_id, batch_no, parcel_id, crop, harvest_date, yield_amount, grade, lab_status)
        VALUES ('default', ?, ?, ?, ?, ?, ?, 'untested')
        """, batchNo, parcelId, crop, Date.valueOf(harvestDate), yieldAmount, grade);
  }

  /**
   * 编辑批次。
   *
   * @param batchNo     批次号
   * @param parcelId    地块 id
   * @param crop        作物
   * @param harvestDate 采收日期
   * @param yieldAmount 产量
   * @param grade       等级，可为空
   * @return 受影响行数
   */
  public int updateBatch(String batchNo, long parcelId, String crop, LocalDate harvestDate,
      double yieldAmount, String grade) {
    return jdbcTemplate.update("""
        UPDATE trace_batch
           SET parcel_id = ?, crop = ?, harvest_date = ?, yield_amount = ?, grade = ?
         WHERE batch_no = ?
        """, parcelId, crop, Date.valueOf(harvestDate), yieldAmount, grade, batchNo);
  }

  /**
   * 校验地块是否存在。
   *
   * @param parcelId 地块 id
   * @return 是否存在
   */
  public boolean existsParcel(long parcelId) {
    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM farm_parcel WHERE id = ?", Long.class, parcelId);
    return count != null && count > 0;
  }

  /**
   * 查询地块所属园区名称。
   *
   * @param parcelId 地块 id
   * @return 园区名称，不存在为空串
   */
  public String findParkName(long parcelId) {
    List<String> names = jdbcTemplate.queryForList("""
        SELECT COALESCE(k.name, '')
          FROM farm_parcel p
          LEFT JOIN farm_park k ON k.id = p.park_id
         WHERE p.id = ?
        """, String.class, parcelId);
    return names.isEmpty() ? "" : names.get(0);
  }

  // -------------------------------------------------------------- 检测记录

  /**
   * 查询批次的农残检测记录。
   *
   * @param batchId 批次 id
   * @return 检测记录，按检测日期升序
   */
  public List<LabTestVO> findLabTests(long batchId) {
    return jdbcTemplate.query("""
        SELECT id, item, result,
               COALESCE(value, '') AS value,
               COALESCE(standard, '') AS standard,
               COALESCE(tester, '') AS tester,
               test_date
          FROM trace_lab_test
         WHERE batch_id = ?
         ORDER BY test_date, id
        """, (resultSet, rowNum) -> new LabTestVO(
        resultSet.getLong("id"),
        resultSet.getString("item"),
        resultSet.getString("result"),
        resultSet.getString("value"),
        resultSet.getString("standard"),
        resultSet.getString("tester"),
        toDateString(resultSet.getObject("test_date", LocalDate.class))
    ), batchId);
  }

  /**
   * 录入检测记录，回写批次检测状态。
   *
   * @param batchId  批次 id
   * @param item     检测项目
   * @param result   检测结果
   * @param value    实测值，可为空
   * @param standard 标准限值，可为空
   * @param tester   检测机构/人，可为空
   * @param testDate 检测日期
   */
  public void insertLabTest(long batchId, String item, String result, String value,
      String standard, String tester, LocalDate testDate) {
    jdbcTemplate.update("""
        INSERT INTO trace_lab_test
            (tenant_id, batch_id, item, result, value, standard, tester, test_date)
        VALUES ('default', ?, ?, ?, ?, ?, ?, ?)
        """, batchId, item, result, value, standard, tester, Date.valueOf(testDate));
    if (!"待检测".equals(result)) {
      jdbcTemplate.update("UPDATE trace_batch SET lab_status = 'tested' WHERE id = ?", batchId);
    }
  }

  // -------------------------------------------------------------- 生长记录

  /**
   * 查询批次生长记录。
   *
   * @param batchId 批次 id
   * @return 记录，按日期升序
   */
  public List<TraceRecordVO> findRecords(long batchId) {
    return jdbcTemplate.query("""
        SELECT id, record_date, content
          FROM trace_record
         WHERE batch_id = ?
         ORDER BY record_date, id
        """, (resultSet, rowNum) -> new TraceRecordVO(
        resultSet.getLong("id"),
        toDateString(resultSet.getObject("record_date", LocalDate.class)),
        resultSet.getString("content")
    ), batchId);
  }

  // ---------------------------------------------------------------- 溯源码

  /**
   * 查询批次已生成的溯源码。
   *
   * @param batchId 批次 id
   * @return 溯源码列表
   */
  public List<TraceCodeVO> findCodes(long batchId) {
    return jdbcTemplate.query("""
        SELECT id, code, created_at, scan_count
          FROM trace_qrcode
         WHERE batch_id = ?
         ORDER BY code
        """, (resultSet, rowNum) -> new TraceCodeVO(
        resultSet.getLong("id"),
        resultSet.getString("code"),
        toDateTimeString(resultSet.getTimestamp("created_at")),
        resultSet.getInt("scan_count")
    ), batchId);
  }

  /**
   * 生成溯源码，编号自批次内已有数量递增。
   *
   * @param batchId  批次 id
   * @param batchNo  批次号
   * @param count    生成数量
   * @return 生成的溯源码
   */
  public List<String> insertCodes(long batchId, String batchNo, int count) {
    long base = countExistingCodes(batchId);
    List<String> codes = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      String code = String.format("%s-%04d", batchNo, base + 1 + i);
      jdbcTemplate.update("""
          INSERT INTO trace_qrcode (tenant_id, code, batch_id)
          VALUES ('default', ?, ?)
          """, code, batchId);
      codes.add(code);
    }
    return codes;
  }

  private long countExistingCodes(long batchId) {
    Long count = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM trace_qrcode WHERE batch_id = ?", Long.class, batchId);
    return count == null ? 0L : count;
  }

  /**
   * 按溯源码查询批次 id 与累计扫码次数。
   *
   * @param code 溯源码
   * @return 溯源码记录
   */
  public Optional<QrcodeRow> findQrcode(String code) {
    List<QrcodeRow> rows = jdbcTemplate.query("""
        SELECT batch_id, scan_count
          FROM trace_qrcode
         WHERE code = ?
        """, (resultSet, rowNum) -> new QrcodeRow(
        resultSet.getLong("batch_id"),
        resultSet.getInt("scan_count")
    ), code);
    return rows.stream().findFirst();
  }

  /**
   * 累加扫码次数。
   *
   * @param code 溯源码
   */
  public void incrementScan(String code) {
    jdbcTemplate.update("UPDATE trace_qrcode SET scan_count = scan_count + 1 WHERE code = ?", code);
  }

  // ------------------------------------------------------------ 展示配置

  /**
   * 查询批次扫码页展示配置。
   *
   * @param batchId 批次 id
   * @return 展示配置，未配置为空
   */
  public Optional<TraceConfigVO> findConfig(long batchId) {
    List<TraceConfigVO> rows = jdbcTemplate.query("""
        SELECT b.batch_no, c.show_items, c.updated_at
          FROM trace_config c
          JOIN trace_batch b ON b.id = c.batch_id
         WHERE c.batch_id = ?
        """, (resultSet, rowNum) -> new TraceConfigVO(
        resultSet.getString("batch_no"),
        fromJson(resultSet.getString("show_items")),
        toDateTimeString(resultSet.getTimestamp("updated_at"))
    ), batchId);
    return rows.stream().findFirst();
  }

  /**
   * 保存展示配置（按批次唯一，存在则覆盖）。
   *
   * @param batchId   批次 id
   * @param showItems 展示项
   */
  public void saveConfig(long batchId, List<String> showItems) {
    int updated = jdbcTemplate.update("""
        UPDATE trace_config SET show_items = ?, updated_at = NOW() WHERE batch_id = ?
        """, toJson(showItems), batchId);
    if (updated == 0) {
      jdbcTemplate.update("""
          INSERT INTO trace_config (tenant_id, batch_id, show_items, updated_at)
          VALUES ('default', ?, ?, NOW())
          """, batchId, toJson(showItems));
    }
  }

  // -------------------------------------------------------------- 扫码快照

  /**
   * 首次扫码时留档快照，已存在则不再覆盖。
   *
   * @param batchNo 批次号
   * @param json    快照内容
   */
  public void recordFirstScan(String batchNo, String json) {
    jdbcTemplate.update("""
        INSERT INTO trace_snapshot (tenant_id, batch_no, snapshot, published_at)
        VALUES ('default', ?, ?, NOW())
        ON DUPLICATE KEY UPDATE batch_no = batch_no
        """, batchNo, json);
  }

  // ---------------------------------------------------------------- 环境

  /**
   * 查询地块最新一次环境读数，转换为扫码页展示项。
   *
   * @param parcelId 地块 id
   * @return 环境展示项，无数据时为空数组
   */
  public List<PublicTraceVO.EnvItem> findEnv(long parcelId) {
    List<PublicTraceVO.EnvItem> items = new ArrayList<>();
    jdbcTemplate.query("""
        SELECT s.temperature, s.humidity, s.soil_moisture, s.co2
          FROM iot_sensor_data s
          JOIN iot_device d ON d.id = s.device_id
         WHERE d.parcel_id = ?
         ORDER BY s.reported_at DESC
         LIMIT 1
        """, (resultSet, rowNum) -> {
      Double temperature = resultSet.getObject("temperature", Double.class);
      Double humidity = resultSet.getObject("humidity", Double.class);
      Double soilMoisture = resultSet.getObject("soil_moisture", Double.class);
      Integer co2 = resultSet.getObject("co2", Integer.class);
      if (temperature != null) {
        items.add(new PublicTraceVO.EnvItem("温度", trimNumber(temperature) + "℃"));
      }
      if (humidity != null) {
        items.add(new PublicTraceVO.EnvItem("湿度", trimNumber(humidity) + "%"));
      }
      if (soilMoisture != null) {
        items.add(new PublicTraceVO.EnvItem("土壤湿度", trimNumber(soilMoisture) + "%"));
      }
      if (co2 != null) {
        items.add(new PublicTraceVO.EnvItem("CO₂", co2 + "ppm"));
      }
      return null;
    }, parcelId);
    return items;
  }

  private String trimNumber(double value) {
    if (value == Math.floor(value)) {
      return String.valueOf((long) value);
    }
    return String.valueOf(value);
  }

  // ---------------------------------------------------------------- 工具

  private void appendBatchFilters(StringBuilder sql, List<Object> args, String status,
      Long parcelId, String keyword) {
    if (StringUtils.hasText(status)) {
      sql.append(" AND b.lab_status = ?");
      args.add(status.trim());
    }
    if (parcelId != null) {
      sql.append(" AND b.parcel_id = ?");
      args.add(parcelId);
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (b.batch_no LIKE ? OR b.crop LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
  }

  private static String toJson(List<String> items) {
    try {
      return MAPPER.writeValueAsString(items);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("展示项序列化失败", exception);
    }
  }

  private static List<String> fromJson(String json) {
    if (!StringUtils.hasText(json)) {
      return List.of();
    }
    try {
      return MAPPER.readValue(json, new TypeReference<List<String>>() {
      });
    } catch (JsonProcessingException exception) {
      return List.of();
    }
  }

  private static String toDateString(LocalDate value) {
    return value == null ? "" : value.toString();
  }

  private static String toDateTimeString(Timestamp value) {
    return value == null ? "" : TimeFormats.dateTime(value.toLocalDateTime());
  }

  /**
   * 溯源码行（批次 id 与扫码次数）。
   *
   * @param batchId   批次 id
   * @param scanCount 累计扫码次数
   */
  public record QrcodeRow(long batchId, int scanCount) {
  }
}
