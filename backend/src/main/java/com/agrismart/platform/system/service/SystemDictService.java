package com.agrismart.platform.system.service;

import com.agrismart.platform.common.exception.BusinessException;
import com.agrismart.platform.common.exception.ErrorCode;
import com.agrismart.platform.common.util.TimeFormats;
import com.agrismart.platform.system.dto.DictItemsRequest;
import com.agrismart.platform.system.repository.SystemDictRepository;
import com.agrismart.platform.system.repository.SystemDictRepository.ItemRow;
import com.agrismart.platform.system.repository.SystemDictRepository.TypeRow;
import com.agrismart.platform.system.vo.DictListVO;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 数据字典业务服务。
 *
 * <p>对应接口设计报告 5.16：按分类查询字典项，保存时支持新增、更新与
 * 删除未提交的字典项。</p>
 */
@Service
public class SystemDictService {

  private static final Logger log = LoggerFactory.getLogger(SystemDictService.class);

  private final SystemDictRepository dictRepository;
  private final SystemLogService logService;

  public SystemDictService(SystemDictRepository dictRepository, SystemLogService logService) {
    this.dictRepository = dictRepository;
    this.logService = logService;
  }

  /**
   * 字典查询。
   *
   * @param type 分类编码，可为空；为空时返回全部字典
   * @return 字典列表
   */
  public DictListVO list(String type) {
    if (StringUtils.hasText(type)) {
      TypeRow typeRow = dictRepository.findByCode(type.trim())
          .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "字典类型不存在"));
      return new DictListVO(1, List.of(toDict(typeRow)));
    }
    List<DictListVO.Dict> records = dictRepository.findTypes().stream()
        .map(this::toDict)
        .toList();
    log.info("字典查询完成 type={} total={}", type, records.size());
    return new DictListVO(records.size(), records);
  }

  /**
   * 保存字典项。
   *
   * @param type       分类编码
   * @param request    字典项请求
   * @param operatorId 操作人 id
   * @return 保存后的字典
   */
  @Transactional
  public DictListVO.Dict save(String type, DictItemsRequest request, Long operatorId) {
    String code = type.trim();
    TypeRow typeRow = dictRepository.findByCode(code)
        .orElseGet(() -> dictRepository.createType(code, code));

    List<Long> keepIds = new ArrayList<>();
    for (DictItemsRequest.Item item : request.items()) {
      int sort = item.sort() == null ? 0 : item.sort();
      boolean enabled = item.enabled() == null || item.enabled();
      String label = item.label().trim();
      String value = item.value().trim();
      long id = 0L;
      if (item.id() != null && item.id() > 0) {
        int updated = dictRepository.updateItem(typeRow.id(), item.id(), label, value, sort, enabled);
        if (updated > 0) {
          id = item.id();
        }
      }
      if (id == 0L) {
        id = dictRepository.insertItem(typeRow.id(), label, value, sort, enabled);
      }
      keepIds.add(id);
    }
    dictRepository.deleteItemsNotIn(typeRow.id(), keepIds);

    logService.recordSystem(operatorId,
        "保存字典「" + typeRow.code() + "」共 " + keepIds.size() + " 项");
    log.info("字典保存完成 type={} items={}", code, keepIds.size());
    return toDict(typeRow);
  }

  private DictListVO.Dict toDict(TypeRow typeRow) {
    List<DictListVO.Item> items = dictRepository.findItems(typeRow.id()).stream()
        .map(this::toItem)
        .toList();
    String updatedAt = TimeFormats.dateTime(LocalDateTime.now());
    return new DictListVO.Dict(typeRow.code(), typeRow.name(), updatedAt, items);
  }

  private DictListVO.Item toItem(ItemRow row) {
    return new DictListVO.Item(row.id(), row.label(), row.value(), row.sort(), row.enabled());
  }
}
