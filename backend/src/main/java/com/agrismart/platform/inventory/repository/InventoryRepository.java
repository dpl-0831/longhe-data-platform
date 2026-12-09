package com.agrismart.platform.inventory.repository;

import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.inventory.vo.MaterialVO;
import com.agrismart.platform.inventory.vo.PesticideVO;
import com.agrismart.platform.inventory.vo.RecordVO;
import java.sql.Date;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

/**
 * 农资库存数据访问层。
 *
 * <p>对应 inv_material 与 inv_record：物料分页与增改、出入库记录写入、
 * 出库库存条件扣减（stock &gt;= qty 才允许）、库存汇总预警，以及农药使用台账
 * （取自 farm_pesticide_usage）查询。</p>
 */
@Repository
public class InventoryRepository {

  private static final String MATERIAL_COLUMNS = """
      SELECT id, name, category, COALESCE(spec, '') AS spec, unit,
             stock, threshold
        FROM inv_material
      """;

  private static final RowMapper<MaterialVO> MATERIAL_ROW = (resultSet, rowNum) -> {
    double stock = resultSet.getDouble("stock");
    double threshold = resultSet.getDouble("threshold");
    return new MaterialVO(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getString("category"),
        resultSet.getString("spec"),
        resultSet.getString("unit"),
        stock,
        threshold,
        stock <= threshold ? "low" : "normal",
        ""
    );
  };

  private static final String RECORD_COLUMNS = """
      SELECT r.id, r.material_id, m.name AS material_name, UPPER(r.type) AS type, r.qty,
             COALESCE(r.party, '') AS party, r.created_at
        FROM inv_record r
        LEFT JOIN inv_material m ON m.id = r.material_id
      """;

  private static final RowMapper<RecordVO> RECORD_ROW = (resultSet, rowNum) -> new RecordVO(
      resultSet.getLong("id"),
      resultSet.getLong("material_id"),
      resultSet.getString("material_name"),
      resultSet.getString("type"),
      resultSet.getDouble("qty"),
      resultSet.getString("party"),
      toDateTimeString(resultSet.getTimestamp("created_at"))
  );

  private final JdbcTemplate jdbcTemplate;

  public InventoryRepository(JdbcTemplate jdbcTemplate) {
    this.jdbcTemplate = jdbcTemplate;
  }

  // ---------------------------------------------------------------- 物料

  /**
   * 统计物料数量。
   *
   * @param category 分类，可为空
   * @param keyword  名称/规格关键字，可为空
   * @return 总数
   */
  public long countMaterials(String category, String keyword) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM inv_material WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendMaterialFilters(sql, args, category, keyword);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询物料。
   *
   * @param category 分类，可为空
   * @param keyword  关键字，可为空
   * @param offset   偏移量
   * @param size     每页条数
   * @return 物料列表
   */
  public List<MaterialVO> findMaterials(String category, String keyword, int offset, int size) {
    StringBuilder sql = new StringBuilder(MATERIAL_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendMaterialFilters(sql, args, category, keyword);
    sql.append(" ORDER BY id LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), MATERIAL_ROW, args.toArray());
  }

  /**
   * 按 id 查询物料。
   *
   * @param id 物料 id
   * @return 物料
   */
  public Optional<MaterialVO> findMaterial(long id) {
    List<MaterialVO> rows = jdbcTemplate.query(MATERIAL_COLUMNS + " WHERE id = ?",
        MATERIAL_ROW, id);
    return rows.stream().findFirst();
  }

  /**
   * 按名称查询物料（新增后回查使用）。
   *
   * @param name 物料名称
   * @return 物料
   */
  public Optional<MaterialVO> findMaterialByName(String name) {
    List<MaterialVO> rows = jdbcTemplate.query(MATERIAL_COLUMNS + " WHERE name = ?",
        MATERIAL_ROW, name);
    return rows.stream().findFirst();
  }

  /**
   * 物料名称是否已被其他物料占用。
   *
   * @param name      物料名称
   * @param excludeId 排除的物料 id，新增时为 null
   * @return 是否存在
   */
  public boolean existsName(String name, Long excludeId) {
    StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM inv_material WHERE name = ?");
    List<Object> args = new ArrayList<>();
    args.add(name);
    if (excludeId != null) {
      sql.append(" AND id <> ?");
      args.add(excludeId);
    }
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count != null && count > 0;
  }

  /**
   * 新增物料。
   *
   * @param name      名称
   * @param category  分类
   * @param spec      规格，可为空
   * @param unit      单位
   * @param stock     初始库存
   * @param threshold 预警阈值
   */
  public void insertMaterial(String name, String category, String spec, String unit,
      double stock, double threshold) {
    jdbcTemplate.update("""
        INSERT INTO inv_material (tenant_id, name, category, spec, unit, stock, threshold)
        VALUES ('default', ?, ?, ?, ?, ?, ?)
        """, name, category, spec, unit, stock, threshold);
  }

  /**
   * 编辑物料（不调整已有库存）。
   *
   * @param id        物料 id
   * @param name      名称
   * @param category  分类
   * @param spec      规格，可为空
   * @param unit      单位
   * @param threshold 预警阈值
   * @return 受影响行数
   */
  public int updateMaterial(long id, String name, String category, String spec, String unit,
      double threshold) {
    return jdbcTemplate.update("""
        UPDATE inv_material
           SET name = ?, category = ?, spec = ?, unit = ?, threshold = ?
         WHERE id = ?
        """, name, category, spec, unit, threshold, id);
  }

  /**
   * 库存增减：仅当扣减后不为负数时生效，出库超量时受影响行数为 0。
   *
   * @param id    物料 id
   * @param delta 增减量（入库为正，出库为负）
   * @return 受影响行数
   */
  public int adjustStock(long id, double delta) {
    if (delta >= 0) {
      return jdbcTemplate.update(
          "UPDATE inv_material SET stock = stock + ? WHERE id = ?", delta, id);
    }
    return jdbcTemplate.update(
        "UPDATE inv_material SET stock = stock + ? WHERE id = ? AND stock >= ?",
        delta, id, -delta);
  }

  // ------------------------------------------------------------ 出入库记录

  /**
   * 统计出入库记录数量。
   *
   * @param type       类型 IN/OUT，可为空
   * @param materialId 物料 id，可为空
   * @param keyword    物料名/经办人关键字，可为空
   * @param startDate  发生日期起，可为空
   * @param endDate    发生日期止，可为空
   * @return 总数
   */
  public long countRecords(String type, Long materialId, String keyword, LocalDate startDate,
      LocalDate endDate) {
    StringBuilder sql = new StringBuilder(
        "SELECT COUNT(*) FROM inv_record r WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendRecordFilters(sql, args, type, materialId, keyword, startDate, endDate);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询出入库记录。
   *
   * @param type       类型，可为空
   * @param materialId 物料 id，可为空
   * @param keyword    关键字，可为空
   * @param startDate  发生日期起，可为空
   * @param endDate    发生日期止，可为空
   * @param offset     偏移量
   * @param size       每页条数
   * @return 记录列表
   */
  public List<RecordVO> findRecords(String type, Long materialId, String keyword,
      LocalDate startDate, LocalDate endDate, int offset, int size) {
    StringBuilder sql = new StringBuilder(RECORD_COLUMNS).append(" WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendRecordFilters(sql, args, type, materialId, keyword, startDate, endDate);
    sql.append(" ORDER BY r.created_at DESC, r.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), RECORD_ROW, args.toArray());
  }

  /**
   * 新增出入库记录。
   *
   * @param materialId 物料 id
   * @param type       类型 IN/OUT
   * @param qty        数量
   * @param party      经办人，可为空
   * @param occurredAt 发生日期
   * @return 新记录 id
   */
  public long insertRecord(long materialId, String type, double qty, String party,
      LocalDate occurredAt) {
    KeyHolder keyHolder = new GeneratedKeyHolder();
    jdbcTemplate.update(connection -> {
      var statement = connection.prepareStatement("""
          INSERT INTO inv_record (tenant_id, material_id, type, qty, party, created_at)
          VALUES ('default', ?, ?, ?, ?, ?)
          """, Statement.RETURN_GENERATED_KEYS);
      statement.setLong(1, materialId);
      statement.setString(2, type);
      statement.setDouble(3, qty);
      statement.setString(4, party);
      statement.setDate(5, Date.valueOf(occurredAt));
      return statement;
    }, keyHolder);
    return keyHolder.getKey().longValue();
  }

  /**
   * 按 id 查询出入库记录。
   *
   * @param id 记录 id
   * @return 记录
   */
  public Optional<RecordVO> findRecord(long id) {
    List<RecordVO> rows = jdbcTemplate.query(RECORD_COLUMNS + " WHERE r.id = ?",
        RECORD_ROW, id);
    return rows.stream().findFirst();
  }

  // ---------------------------------------------------------------- 汇总

  /**
   * 库存汇总：物料种类、库存总量、低库存清单与按分类合计。
   *
   * @return 汇总结果
   */
  public InventorySummaryRow summary() {
    Long totalMaterials = jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM inv_material", Long.class);
    Double totalStock = jdbcTemplate.queryForObject(
        "SELECT COALESCE(SUM(stock), 0) FROM inv_material", Double.class);

    List<MaterialVO> lowStock = jdbcTemplate.query(
        MATERIAL_COLUMNS + " WHERE stock <= threshold ORDER BY stock",
        MATERIAL_ROW);

    Map<String, Double> byCategory = new LinkedHashMap<>();
    jdbcTemplate.query(
        "SELECT category, COALESCE(SUM(stock), 0) AS total FROM inv_material"
            + " GROUP BY category ORDER BY category",
        (RowCallbackHandler) resultSet -> byCategory.put(resultSet.getString("category"),
            resultSet.getDouble("total")));

    return new InventorySummaryRow(
        totalMaterials == null ? 0L : totalMaterials,
        totalStock == null ? 0D : totalStock,
        lowStock,
        byCategory);
  }

  // ------------------------------------------------------------ 农药台账

  /**
   * 统计农药使用台账条数。
   *
   * @param parcelId 地块 id，可为空
   * @param keyword  农药名称关键字，可为空
   * @param startDate 使用日期起，可为空
   * @param endDate   使用日期止，可为空
   * @return 总数
   */
  public long countPesticides(Long parcelId, String keyword, LocalDate startDate,
      LocalDate endDate) {
    StringBuilder sql = new StringBuilder(
        "SELECT COUNT(*) FROM farm_pesticide_usage u WHERE 1 = 1");
    List<Object> args = new ArrayList<>();
    appendPesticideFilters(sql, args, parcelId, keyword, startDate, endDate);
    Long count = jdbcTemplate.queryForObject(sql.toString(), Long.class, args.toArray());
    return count == null ? 0L : count;
  }

  /**
   * 分页查询农药使用台账。
   *
   * @param parcelId   地块 id，可为空
   * @param keyword    农药名称关键字，可为空
   * @param startDate  使用日期起，可为空
   * @param endDate    使用日期止，可为空
   * @param offset     偏移量
   * @param size       每页条数
   * @return 台账列表
   */
  public List<PesticideVO> findPesticides(Long parcelId, String keyword, LocalDate startDate,
      LocalDate endDate, int offset, int size) {
    StringBuilder sql = new StringBuilder("""
        SELECT u.id, u.drug_name, u.reg_no, u.parcel_id,
               COALESCE(p.name, '') AS parcel_name, COALESCE(u.crop, '') AS crop,
               u.used_at, u.dose, u.interval_days, u.recycled,
               COALESCE(s.name, '') AS operator_name
          FROM farm_pesticide_usage u
          LEFT JOIN farm_parcel p ON p.id = u.parcel_id
          LEFT JOIN sys_user s ON s.id = u.operator_id
         WHERE 1 = 1
        """);
    List<Object> args = new ArrayList<>();
    appendPesticideFilters(sql, args, parcelId, keyword, startDate, endDate);
    sql.append(" ORDER BY u.used_at DESC, u.id DESC LIMIT ? OFFSET ?");
    args.add(size);
    args.add(offset);
    return jdbcTemplate.query(sql.toString(), (resultSet, rowNum) -> new PesticideVO(
        resultSet.getLong("id"),
        resultSet.getString("drug_name"),
        resultSet.getString("reg_no"),
        resultSet.getLong("parcel_id"),
        resultSet.getString("parcel_name"),
        resultSet.getString("crop"),
        toDateString(resultSet.getObject("used_at", LocalDate.class)),
        resultSet.getString("dose"),
        resultSet.getInt("interval_days"),
        resultSet.getBoolean("recycled"),
        resultSet.getString("operator_name")
    ), args.toArray());
  }

  // ---------------------------------------------------------------- 过滤

  private void appendMaterialFilters(StringBuilder sql, List<Object> args, String category,
      String keyword) {
    if (StringUtils.hasText(category)) {
      sql.append(" AND category = ?");
      args.add(category.trim());
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (name LIKE ? OR spec LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
  }

  private void appendRecordFilters(StringBuilder sql, List<Object> args, String type,
      Long materialId, String keyword, LocalDate startDate, LocalDate endDate) {
    if (StringUtils.hasText(type)) {
      sql.append(" AND LOWER(r.type) = LOWER(?)");
      args.add(type.trim());
    }
    if (materialId != null) {
      sql.append(" AND r.material_id = ?");
      args.add(materialId);
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (m.name LIKE ? OR r.party LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
    if (startDate != null) {
      sql.append(" AND DATE(r.created_at) >= ?");
      args.add(startDate.toString());
    }
    if (endDate != null) {
      sql.append(" AND DATE(r.created_at) <= ?");
      args.add(endDate.toString());
    }
  }

  private void appendPesticideFilters(StringBuilder sql, List<Object> args, Long parcelId,
      String keyword, LocalDate startDate, LocalDate endDate) {
    if (parcelId != null) {
      sql.append(" AND u.parcel_id = ?");
      args.add(parcelId);
    }
    if (StringUtils.hasText(keyword)) {
      sql.append(" AND (u.drug_name LIKE ? OR u.reg_no LIKE ?)");
      String like = "%" + keyword.trim() + "%";
      args.add(like);
      args.add(like);
    }
    if (startDate != null) {
      sql.append(" AND DATE(u.used_at) >= ?");
      args.add(startDate.toString());
    }
    if (endDate != null) {
      sql.append(" AND DATE(u.used_at) <= ?");
      args.add(endDate.toString());
    }
  }

  private static String toDateString(LocalDate value) {
    return value == null ? "" : value.toString();
  }

  private static String toDateTimeString(Timestamp value) {
    return value == null ? "" : TimeFormats.dateTime(value.toLocalDateTime());
  }

  /**
   * 库存汇总中间结果。
   *
   * @param totalMaterials 物料种类数
   * @param totalStock     库存总量
   * @param lowStock       低库存清单
   * @param byCategory     按分类库存合计
   */
  public record InventorySummaryRow(
      long totalMaterials,
      double totalStock,
      List<MaterialVO> lowStock,
      Map<String, Double> byCategory
  ) {
  }
}
