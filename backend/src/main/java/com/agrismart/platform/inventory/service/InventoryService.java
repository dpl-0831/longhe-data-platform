package com.agrismart.platform.inventory.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.inventory.dto.MaterialRequest;
import com.agrismart.platform.inventory.dto.RecordRequest;
import com.agrismart.platform.inventory.repository.InventoryRepository;
import com.agrismart.platform.inventory.repository.InventoryRepository.InventorySummaryRow;
import com.agrismart.platform.inventory.vo.MaterialVO;
import com.agrismart.platform.inventory.vo.PesticideVO;
import com.agrismart.platform.inventory.vo.RecordVO;
import com.agrismart.platform.inventory.vo.SummaryVO;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 农资库存业务服务。
 *
 * <p>对应农资库存管理：物料分页与增改、出入库登记、库存汇总预警与农药使用台账。
 * 出库走条件扣减（stock &gt;= qty），超量返回 40901，物料名称重复返回 40908。</p>
 */
@Service
public class InventoryService {

  private static final Logger log = LoggerFactory.getLogger(InventoryService.class);

  private static final String TYPE_IN = "IN";

  private final InventoryRepository inventoryRepository;

  public InventoryService(InventoryRepository inventoryRepository) {
    this.inventoryRepository = inventoryRepository;
  }

  /**
   * 物料分页列表。
   *
   * @param page     页码
   * @param size     每页条数
   * @param category 分类，可为空
   * @param keyword  名称/规格关键字，可为空
   * @return 分页结果
   */
  public PageVO<MaterialVO> listMaterials(int page, int size, String category, String keyword) {
    long total = inventoryRepository.countMaterials(category, keyword);
    List<MaterialVO> records = inventoryRepository.findMaterials(category, keyword,
        (page - 1) * size, size);
    log.info("物料列表查询完成 page={} size={} category={} keyword={} total={}",
        page, size, category, keyword, total);
    return new PageVO<>(total, page, size, records);
  }

  /**
   * 新增物料，初始库存缺省为 0。
   *
   * @param request 新增请求
   * @return 新增后的物料
   */
  public MaterialVO createMaterial(MaterialRequest request) {
    String name = request.name().trim();
    if (inventoryRepository.existsName(name, null)) {
      throw new BusinessException(ErrorCode.DATA_DUPLICATED, "物料名称已存在");
    }
    double stock = request.stock() == null ? 0D : request.stock();
    inventoryRepository.insertMaterial(name, request.category(), trimToNull(request.spec()),
        request.unit().trim(), stock, request.threshold());
    MaterialVO created = inventoryRepository.findMaterialByName(name)
        .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "物料新增失败"));
    log.info("新增物料完成 id={} name={} category={} stock={}",
        created.id(), name, request.category(), stock);
    return created;
  }

  /**
   * 编辑物料基础信息，不直接改写已有库存。
   *
   * @param id      物料 id
   * @param request 编辑请求
   * @return 编辑后的物料
   */
  public MaterialVO updateMaterial(long id, MaterialRequest request) {
    requireMaterial(id);
    String name = request.name().trim();
    if (inventoryRepository.existsName(name, id)) {
      throw new BusinessException(ErrorCode.DATA_DUPLICATED, "物料名称已存在");
    }
    int updated = inventoryRepository.updateMaterial(id, name, request.category(),
        trimToNull(request.spec()), request.unit().trim(), request.threshold());
    if (updated == 0) {
      throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "农资物料不存在");
    }
    log.info("编辑物料完成 id={} name={} category={}", id, name, request.category());
    return requireMaterial(id);
  }

  /**
   * 出入库登记：先条件增减库存，再写入流水。
   *
   * @param request 出入库请求
   * @return 新增的流水记录
   */
  @Transactional
  public RecordVO createRecord(RecordRequest request) {
    MaterialVO material = requireMaterial(request.materialId());
    boolean inbound = TYPE_IN.equalsIgnoreCase(request.type().trim());
    double delta = (inbound ? 1 : -1) * request.qty();

    int updated = inventoryRepository.adjustStock(material.id(), delta);
    if (updated == 0) {
      throw new BusinessException(ErrorCode.STOCK_INSUFFICIENT,
          "库存不足，当前库存 " + material.stock() + material.unit());
    }

    LocalDate occurredAt = request.occurredAt() == null ? LocalDate.now() : request.occurredAt();
    long recordId = inventoryRepository.insertRecord(material.id(),
        request.type().trim().toUpperCase(Locale.ROOT), request.qty(),
        trimToNull(request.party()), occurredAt);
    RecordVO created = inventoryRepository.findRecord(recordId)
        .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "出入库登记失败"));
    log.info("出入库登记完成 recordId={} materialId={} name={} type={} qty={} occurredAt={}",
        recordId, material.id(), material.name(), request.type(), request.qty(), occurredAt);
    return created;
  }

  /**
   * 出入库记录分页列表。
   *
   * @param page       页码
   * @param size       每页条数
   * @param type       类型 IN/OUT，可为空
   * @param materialId 物料 id，可为空
   * @param keyword    物料名/经办人关键字，可为空
   * @param startDate  发生日期起，可为空
   * @param endDate    发生日期止，可为空
   * @return 分页结果
   */
  public PageVO<RecordVO> listRecords(int page, int size, String type, Long materialId,
      String keyword, LocalDate startDate, LocalDate endDate) {
    long total = inventoryRepository.countRecords(type, materialId, keyword, startDate, endDate);
    List<RecordVO> records = inventoryRepository.findRecords(type, materialId, keyword,
        startDate, endDate, (page - 1) * size, size);
    log.info("出入库记录查询完成 page={} size={} type={} materialId={} total={}",
        page, size, type, materialId, total);
    return new PageVO<>(total, page, size, records);
  }

  /**
   * 库存汇总与低库存预警。
   *
   * @return 汇总结果
   */
  public SummaryVO summary() {
    InventorySummaryRow row = inventoryRepository.summary();
    log.info("库存汇总查询完成 materials={} stock={} low={}",
        row.totalMaterials(), row.totalStock(), row.lowStock().size());
    return new SummaryVO(row.totalMaterials(), row.totalStock(), row.lowStock().size(),
        row.lowStock(), row.byCategory());
  }

  /**
   * 农药使用台账分页列表。
   *
   * @param page      页码
   * @param size      每页条数
   * @param parcelId  地块 id，可为空
   * @param keyword   农药名称/登记证号关键字，可为空
   * @param startDate 使用日期起，可为空
   * @param endDate   使用日期止，可为空
   * @return 分页结果
   */
  public PageVO<PesticideVO> listPesticides(int page, int size, Long parcelId, String keyword,
      LocalDate startDate, LocalDate endDate) {
    long total = inventoryRepository.countPesticides(parcelId, keyword, startDate, endDate);
    List<PesticideVO> records = inventoryRepository.findPesticides(parcelId, keyword,
        startDate, endDate, (page - 1) * size, size);
    log.info("农药台账查询完成 page={} size={} parcelId={} keyword={} total={}",
        page, size, parcelId, keyword, total);
    return new PageVO<>(total, page, size, records);
  }

  private MaterialVO requireMaterial(long id) {
    return inventoryRepository.findMaterial(id)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "农资物料不存在"));
  }

  private String trimToNull(String value) {
    return StringUtils.hasText(value) ? value.trim() : null;
  }
}
