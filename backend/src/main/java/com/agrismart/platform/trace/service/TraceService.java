package com.agrismart.platform.trace.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.farm.vo.PageVO;
import com.agrismart.platform.trace.dto.BatchRequest;
import com.agrismart.platform.trace.dto.LabTestRequest;
import com.agrismart.platform.trace.dto.TraceCodeRequest;
import com.agrismart.platform.trace.dto.TraceConfigRequest;
import com.agrismart.platform.trace.repository.TraceRepository;
import com.agrismart.platform.trace.vo.BatchDetailVO;
import com.agrismart.platform.trace.vo.BatchVO;
import com.agrismart.platform.trace.vo.LabTestVO;
import com.agrismart.platform.trace.vo.TraceCodeVO;
import com.agrismart.platform.trace.vo.TraceConfigVO;
import com.agrismart.platform.trace.vo.TraceRecordVO;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 质量溯源业务服务。
 *
 * <p>对应批次登记与编辑、农残检测录入、溯源码生成与扫码页展示配置。
 * 批次号全局唯一（冲突返回 40902），地块不存在返回 42200。</p>
 */
@Service
public class TraceService {

  private static final Logger log = LoggerFactory.getLogger(TraceService.class);

  private static final Set<String> LAB_STATUSES = Set.of("tested", "untested");
  private static final Set<String> GRADES = Set.of("特级", "一级", "二级");

  private final TraceRepository traceRepository;

  public TraceService(TraceRepository traceRepository) {
    this.traceRepository = traceRepository;
  }

  /**
   * 批次分页列表。
   *
   * @param page     页码
   * @param size     每页条数
   * @param status   检测状态 tested/untested，可为空
   * @param parcelId 地块 id，可为空
   * @param keyword  批次号/作物关键字，可为空
   * @return 分页结果
   */
  public PageVO<BatchVO> list(int page, int size, String status, Long parcelId, String keyword) {
    String resolvedStatus = resolveStatus(status);
    long total = traceRepository.countBatches(resolvedStatus, parcelId, keyword);
    List<BatchVO> records = traceRepository.findBatches(resolvedStatus, parcelId, keyword,
        (page - 1) * size, size);
    log.info("批次列表查询完成 page={} size={} status={} parcelId={} keyword={} total={}",
        page, size, resolvedStatus, parcelId, keyword, total);
    return new PageVO<>(total, page, size, records);
  }

  /**
   * 登记批次，批次号缺省时按 PC-yyyyMMdd-NNN 自动生成。
   *
   * @param request 登记请求
   * @return 登记后的批次
   */
  public BatchVO create(BatchRequest request) {
    requireParcel(request.parcelId());
    String batchNo = StringUtils.hasText(request.batchNo())
        ? request.batchNo().trim()
        : traceRepository.nextBatchNo();
    if (traceRepository.existsBatchNo(batchNo)) {
      throw new BusinessException(ErrorCode.TRACE_CODE_DUPLICATED, "批次号已存在：" + batchNo);
    }
    traceRepository.insertBatch(batchNo, request.parcelId(), request.crop().trim(),
        request.harvestDate(), request.yieldAmount(), normalizeGrade(request.grade()));
    log.info("登记批次完成 batchNo={} parcelId={} crop={}",
        batchNo, request.parcelId(), request.crop());
    return require(batchNo);
  }

  /**
   * 批次详情：批次主数据 + 检测记录 + 生长记录 + 溯源码 + 展示配置。
   *
   * @param batchNo 批次号
   * @return 批次详情
   */
  public BatchDetailVO detail(String batchNo) {
    BatchVO batch = require(batchNo);
    List<LabTestVO> labTests = traceRepository.findLabTests(batch.id());
    List<TraceRecordVO> records = traceRepository.findRecords(batch.id());
    List<TraceCodeVO> codes = traceRepository.findCodes(batch.id());
    List<String> showItems = traceRepository.findConfig(batch.id())
        .map(TraceConfigVO::showItems)
        .orElse(List.of());
    log.info("批次详情查询完成 batchNo={} labTests={} records={} codes={}",
        batchNo, labTests.size(), records.size(), codes.size());
    return new BatchDetailVO(batch, labTests, records, codes, showItems);
  }

  /**
   * 编辑批次，批次号不可变更。
   *
   * @param batchNo 批次号
   * @param request 编辑请求
   * @return 编辑后的批次
   */
  public BatchVO update(String batchNo, BatchRequest request) {
    require(batchNo);
    requireParcel(request.parcelId());
    int updated = traceRepository.updateBatch(batchNo, request.parcelId(), request.crop().trim(),
        request.harvestDate(), request.yieldAmount(), normalizeGrade(request.grade()));
    if (updated == 0) {
      throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "采收批次不存在");
    }
    log.info("编辑批次完成 batchNo={} parcelId={} crop={}",
        batchNo, request.parcelId(), request.crop());
    return require(batchNo);
  }

  /**
   * 录入农残检测记录并回写批次检测状态。
   *
   * @param request 检测录入请求
   * @return 新增的检测记录
   */
  public LabTestVO createLabTest(LabTestRequest request) {
    BatchVO batch = require(request.batchNo());
    traceRepository.insertLabTest(batch.id(), request.item().trim(), request.result().trim(),
        trimToNull(request.value()), trimToNull(request.standard()),
        trimToNull(request.tester()), request.testDate());
    List<LabTestVO> tests = traceRepository.findLabTests(batch.id());
    LabTestVO created = tests.get(tests.size() - 1);
    log.info("录入农残检测完成 batchNo={} item={} result={}",
        batch.batchNo(), request.item(), request.result());
    return created;
  }

  /**
   * 生成溯源码，编号自批次内已有数量递增。
   *
   * @param request 生成请求
   * @return 生成的溯源码列表
   */
  public List<String> createCodes(TraceCodeRequest request) {
    BatchVO batch = require(request.batchNo());
    List<String> codes = traceRepository.insertCodes(batch.id(), batch.batchNo(),
        request.count());
    log.info("生成溯源码完成 batchNo={} count={} codes={}",
        batch.batchNo(), codes.size(), codes);
    return codes;
  }

  /**
   * 保存扫码页展示配置。
   *
   * @param batchNo 批次号
   * @param request 配置请求
   * @return 保存后的配置
   */
  public TraceConfigVO saveConfig(String batchNo, TraceConfigRequest request) {
    BatchVO batch = require(batchNo);
    List<String> items = request.showItems().stream().map(String::trim).distinct().toList();
    if (items.isEmpty()) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "展示项不能为空");
    }
    traceRepository.saveConfig(batch.id(), items);
    log.info("保存溯源展示配置完成 batchNo={} items={}", batchNo, items);
    return traceRepository.findConfig(batch.id())
        .orElseGet(() -> new TraceConfigVO(batchNo, items, null));
  }

  private BatchVO require(String batchNo) {
    return traceRepository.findBatch(batchNo)
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "采收批次不存在"));
  }

  private void requireParcel(long parcelId) {
    if (!traceRepository.existsParcel(parcelId)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "地块不存在");
    }
  }

  private String resolveStatus(String status) {
    if (!StringUtils.hasText(status)) {
      return null;
    }
    String resolved = status.trim().toLowerCase(Locale.ROOT);
    if (!LAB_STATUSES.contains(resolved)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "检测状态仅支持 tested/untested");
    }
    return resolved;
  }

  private String normalizeGrade(String grade) {
    if (!StringUtils.hasText(grade)) {
      return null;
    }
    String value = grade.trim();
    if (!GRADES.contains(value)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED,
          "等级仅支持 特级/一级/二级");
    }
    return value;
  }

  private String trimToNull(String value) {
    return StringUtils.hasText(value) ? value.trim() : null;
  }
}
