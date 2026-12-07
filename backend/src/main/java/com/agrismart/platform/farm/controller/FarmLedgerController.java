package com.agrismart.platform.farm.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.farm.service.FarmLedgerService;
import com.agrismart.platform.farm.vo.LedgerVO;
import com.agrismart.platform.farm.vo.PageVO;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 农事台账接口。
 *
 * <p>最终路径为 /api/v1/farm/ledger，聚合已完成工单与农药使用记录，
 * 支持地块与日期区间筛选。</p>
 */
@RestController
@RequestMapping("/v1/farm/ledger")
public class FarmLedgerController {

  private final FarmLedgerService ledgerService;

  public FarmLedgerController(FarmLedgerService ledgerService) {
    this.ledgerService = ledgerService;
  }

  /**
   * 台账列表。
   *
   * @param page      页码，默认 1
   * @param size      每页条数，默认 10
   * @param parcelId  地块过滤，可为空
   * @param keyword   关键字，可为空
   * @param startDate 开始日期，可为空
   * @param endDate   结束日期，可为空
   * @return 台账分页数据
   */
  @GetMapping
  public ApiResponse<PageVO<LedgerVO>> list(
      @RequestParam(defaultValue = "1") @Min(1) int page,
      @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
      @RequestParam(required = false) Long parcelId,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) LocalDate startDate,
      @RequestParam(required = false) LocalDate endDate) {
    return ApiResponse.success(ledgerService.list(page, size, parcelId, keyword, startDate, endDate));
  }
}
