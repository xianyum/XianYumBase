package cn.xianyum.message.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.entity.base.PageResponse;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.message.entity.request.MsgChannelAccountRequest;
import cn.xianyum.message.entity.response.MsgChannelAccountResponse;
import cn.xianyum.message.service.MsgChannelAccountService;
import com.alibaba.fastjson2.JSONObject;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 外部渠道账号接口
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Tag(name = "外部渠道账号接口")
@RestController
@RequestMapping(value = "xym-message/v1/channelAccount")
@OperLog(module = "外部渠道账号")
public class MsgChannelAccountController {

    @Resource
    private MsgChannelAccountService msgChannelAccountService;

    /**
     * 分页查询渠道账号
     *
     * @param request 分页查询请求
     * @return 渠道账号分页数据
     */
    @Operation(summary = "外部渠道账号分页查询")
    @GetMapping(value = "/getPage")
    @SaCheckPermission("message:channel-account:page")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "分页查询渠道账号")
    public Results<MsgChannelAccountResponse> getPage(MsgChannelAccountRequest request) {
        PageResponse<MsgChannelAccountResponse> response = msgChannelAccountService.getPage(request);
        return Results.page(response);
    }

    /**
     * 根据ID查询渠道账号
     *
     * @param id 渠道账号ID
     * @return 渠道账号详情
     */
    @Operation(summary = "外部渠道账号根据ID查询")
    @GetMapping(value = "/getById/{id}")
    @SaCheckPermission("message:channel-account:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "根据ID查询渠道账号")
    public Results<MsgChannelAccountResponse> getById(@PathVariable String id) {
        MsgChannelAccountResponse response = msgChannelAccountService.getById(id);
        return Results.success(response);
    }

    /**
     * 解密查看渠道账号配置
     *
     * @param id 渠道账号ID
     * @return 解密后的配置明文
     */
    @Operation(summary = "解密查看渠道账号配置")
    @GetMapping(value = "/getConfig/{id}")
    @SaCheckPermission("message:channel-account:decrypt")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "解密查看渠道账号配置")
    public Results<JSONObject> getConfig(@PathVariable String id) {
        return Results.success(msgChannelAccountService.getConfig(id));
    }

    /**
     * 保存渠道账号
     *
     * @param request 渠道账号请求
     * @return 操作结果
     */
    @Operation(summary = "外部渠道账号保存")
    @PostMapping(value = "/save")
    @SaCheckPermission("message:channel-account:save")
    @OperLog(operType = OperTypeEnum.ADD, desc = "新增渠道账号")
    public Results<?> save(@RequestBody MsgChannelAccountRequest request) {
        msgChannelAccountService.save(request);
        return Results.success();
    }

    /**
     * 修改渠道账号
     *
     * @param request 渠道账号请求
     * @return 操作结果
     */
    @Operation(summary = "外部渠道账号修改")
    @PutMapping(value = "/update")
    @SaCheckPermission("message:channel-account:update")
    @OperLog(operType = OperTypeEnum.EDIT, desc = "修改渠道账号")
    public Results<?> update(@RequestBody MsgChannelAccountRequest request) {
        msgChannelAccountService.update(request);
        return Results.success();
    }

    /**
     * 删除渠道账号
     *
     * @param ids 渠道账号ID数组
     * @return 操作结果
     */
    @Operation(summary = "外部渠道账号删除")
    @DeleteMapping(value = "/delete")
    @SaCheckPermission("message:channel-account:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除渠道账号")
    public Results<?> delete(@RequestBody String[] ids) {
        msgChannelAccountService.deleteById(ids);
        return Results.success();
    }
}
