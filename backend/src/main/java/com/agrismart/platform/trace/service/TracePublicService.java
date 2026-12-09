package com.agrismart.platform.trace.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.trace.repository.TraceRepository;
import com.agrismart.platform.trace.repository.TraceRepository.QrcodeRow;
import com.agrismart.platform.trace.vo.BatchVO;
import com.agrismart.platform.trace.vo.LabTestVO;
import com.agrismart.platform.trace.vo.PublicTraceVO;
import com.agrismart.platform.trace.vo.TraceRecordVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 消费者扫码溯源服务。
 *
 * <p>对应免登录接口 /v1/public/trace/{code}：校验溯源码、累加扫码次数、
 * 组装批次与检测数据，并在首次扫码时写入防篡改快照留档。</p>
 */
@Service
public class TracePublicService {

  private static final Logger log = LoggerFactory.getLogger(TracePublicService.class);

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private final TraceRepository traceRepository;

  public TracePublicService(TraceRepository traceRepository) {
    this.traceRepository = traceRepository;
  }

  /**
   * 扫码查询溯源信息。
   *
   * @param code 溯源码
   * @return 溯源信息
   */
  public PublicTraceVO h5(String code) {
    QrcodeRow qrcode = traceRepository.findQrcode(code)
        .orElseThrow(() -> new BusinessException(ErrorCode.TRACE_CODE_INVALID,
            "溯源码不存在或已失效"));
    BatchVO batch = traceRepository.findBatchById(qrcode.batchId())
        .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "采收批次不存在"));

    traceRepository.incrementScan(code);

    List<TraceRecordVO> records = traceRepository.findRecords(batch.id());
    List<PublicTraceVO.EnvItem> env = traceRepository.findEnv(batch.parcelId());
    List<LabTestVO> tests = traceRepository.findLabTests(batch.id());
    LabTestVO latestTest = tests.isEmpty() ? null : tests.get(tests.size() - 1);

    PublicTraceVO result = new PublicTraceVO(
        batch.batchNo(),
        batch.crop(),
        batch.parcel(),
        traceRepository.findParkName(batch.parcelId()),
        batch.harvestDate(),
        batch.grade(),
        records,
        env,
        latestTest,
        qrcode.scanCount() + 1);

    recordSnapshot(batch.batchNo(), result);
    log.info("扫码溯源完成 code={} batchNo={} scanCount={}",
        code, batch.batchNo(), result.scanCount());
    return result;
  }

  private void recordSnapshot(String batchNo, PublicTraceVO result) {
    try {
      traceRepository.recordFirstScan(batchNo, MAPPER.writeValueAsString(result));
    } catch (JsonProcessingException exception) {
      log.warn("溯源快照序列化失败 batchNo={}", batchNo, exception);
    }
  }
}
