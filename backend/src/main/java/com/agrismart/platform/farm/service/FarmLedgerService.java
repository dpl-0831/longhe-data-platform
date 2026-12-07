package com.agrismart.platform.farm.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.farm.repository.FarmTaskRepository;
import com.agrismart.platform.farm.vo.LedgerVO;
import com.agrismart.platform.farm.vo.PageVO;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 农事台账业务服务。
 *
 * <p>聚合已完成的农事工单与农药使用记录，按发生时间倒序分页返回，
 * 支持地块、关键字与日期区间筛选。</p>
 */
@Service
public class FarmLedgerService {

  private static final Logger log = LoggerFactory.getLogger(FarmLedgerService.class);

  private final FarmTaskRepository taskRepository;

  public FarmLedgerService(FarmTaskRepository taskRepository) {
    this.taskRepository = taskRepository;
  }

  /**
   * 台账列表。
   *
   * @param page      页码
   * @param size      每页条数
   * @param parcelId  地块过滤，可为空
   * @param keyword   关键字，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @return 分页结果
   */
  public PageVO<LedgerVO> list(int page, int size, Long parcelId, String keyword,
      LocalDate startDate, LocalDate endDate) {
    if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
      throw new BusinessException(ErrorCode.VALIDATION_FAILED, "结束日期不能早于开始日期");
    }
    long total = taskRepository.countLedger(parcelId, keyword, startDate, endDate);
    List<LedgerVO> records = taskRepository.findLedger(parcelId, keyword, startDate, endDate,
        (page - 1) * size, size);
    log.info("农事台账查询完成 page={} size={} parcelId={} keyword={} total={}",
        page, size, parcelId, keyword, total);
    return new PageVO<>(total, page, size, records);
  }
}
