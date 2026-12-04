package com.agrismart.platform.system.controller;

import com.agrismart.platform.common.api.ApiResponse;
import com.agrismart.platform.common.auth.AuthInterceptor;
import com.agrismart.platform.system.dto.DictItemsRequest;
import com.agrismart.platform.system.service.SystemDictService;
import com.agrismart.platform.system.vo.DictListVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据字典接口。
 *
 * <p>对应接口设计报告 5.16 与 3.3：字典查询与字典项保存。</p>
 */
@RestController
@RequestMapping("/v1/system/dicts")
public class SystemDictController {

  private final SystemDictService dictService;

  public SystemDictController(SystemDictService dictService) {
    this.dictService = dictService;
  }

  /**
   * 字典查询。
   *
   * @param type 分类编码，可为空
   * @return 字典列表
   */
  @GetMapping
  public ApiResponse<DictListVO> list(@RequestParam(required = false) String type) {
    return ApiResponse.success(dictService.list(type));
  }

  /**
   * 保存字典项。
   *
   * @param type       分类编码
   * @param request    字典项请求
   * @param operatorId 当前登录用户 id
   * @return 保存后的字典
   */
  @PutMapping("/{type}/items")
  public ApiResponse<DictListVO.Dict> save(@PathVariable String type,
      @Valid @RequestBody DictItemsRequest request,
      @RequestAttribute(name = AuthInterceptor.ATTR_USER_ID, required = false) Long operatorId) {
    return ApiResponse.success(dictService.save(type, request, operatorId));
  }
}
