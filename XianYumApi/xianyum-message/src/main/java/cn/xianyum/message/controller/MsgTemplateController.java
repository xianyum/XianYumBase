package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.message.entity.request.MsgTemplateRequest;
import cn.xianyum.message.entity.response.MsgTemplateResponse;
import cn.xianyum.message.service.MsgTemplateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 渠道模板接口
 */
@Tag(name = "渠道模板接口")
@RestController
@RequestMapping(value = "xym-message/v1/template")
@Slf4j
@OperLog(module = "渠道模板")
public class MsgTemplateController {

    @Autowired
    private MsgTemplateService msgTemplateService;

    @Operation(summary = "渠道模板分页查询")
    @GetMapping(value = "/getPage")
    @SaCheckPermission("message:template:page")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "分页查询渠道模板")
    public Results<MsgTemplateResponse> getPage(MsgTemplateRequest request) {
        PageResponse<MsgTemplateResponse> response = msgTemplateService.getPage(request);
        return Results.page(response);
    }

    @Operation(summary = "渠道模板根据ID查询")
    @GetMapping(value = "/getById/{id}")
    @SaCheckPermission("message:template:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "根据ID查询渠道模板")
    public Results<MsgTemplateResponse> getById(@PathVariable String id) {
        MsgTemplateResponse response = msgTemplateService.getById(id);
        return Results.success(response);
    }

    @Operation(summary = "渠道模板保存")
    @PostMapping(value = "/save")
    @SaCheckPermission("message:template:save")
    @OperLog(operType = OperTypeEnum.ADD, desc = "新增渠道模板")
    public Results<?> save(@RequestBody MsgTemplateRequest request) {
        Integer count = msgTemplateService.save(request);
        if (count > 0) {
            return Results.success();
        }
        return Results.error("保存失败");
    }

    @Operation(summary = "渠道模板修改")
    @PutMapping(value = "/update")
    @SaCheckPermission("message:template:update")
    @OperLog(operType = OperTypeEnum.EDIT, desc = "修改渠道模板")
    public Results<?> update(@RequestBody MsgTemplateRequest request) {
        Integer count = msgTemplateService.update(request);
        if (count > 0) {
            return Results.success();
        }
        return Results.error("修改失败");
    }

    @Operation(summary = "渠道模板删除")
    @DeleteMapping(value = "/delete")
    @SaCheckPermission("message:template:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除渠道模板")
    public Results<?> delete(@RequestBody String[] ids) {
        msgTemplateService.deleteById(ids);
        return Results.success();
    }
}
