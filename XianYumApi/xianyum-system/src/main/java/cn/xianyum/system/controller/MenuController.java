package cn.xianyum.system.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.xianyum.common.annotation.IgnoreDataScope;
import cn.xianyum.common.annotation.OperLog;
import cn.xianyum.common.enums.OperTypeEnum;
import cn.xianyum.common.enums.PlatformTypeEnum;
import cn.xianyum.common.utils.Results;
import cn.xianyum.common.utils.UserContextHolder;
import cn.xianyum.system.entity.po.MenuEntity;
import cn.xianyum.system.entity.request.MenuRequest;
import cn.xianyum.system.entity.response.MenuResponse;
import cn.xianyum.system.entity.response.MenuTreeSelect;
import cn.xianyum.system.service.MenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

/**
 * @author zhangwei
 * @date 2019/5/25 20:06
 * @email 80616059@qq.com
 */
@RestController
@RequestMapping("xym-system/v1/menu")
@Tag(name = "菜单接口")
@OperLog(module = "菜单管理")
public class MenuController {

    @Autowired
    private MenuService menuService;

    /**
     * 导航栏菜单
     */
    @GetMapping("/nav")
    @Operation(summary = "获取导航菜单以及权限")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "获取导航菜单以及权限")
    public Results<List<MenuResponse>> nav() {
        // 客户端类型取自请求头 X-Client-Type，未传时按 PC 处理
        PlatformTypeEnum platformType = PlatformTypeEnum.getByValue(UserContextHolder.getClientType());
        List<MenuResponse> menuResponses = menuService.getUserMenuList(platformType.getCode());
        return Results.success(menuResponses);
    }

    /**
     * 分页查询菜单列表
     */
    @GetMapping("/getPage")
    @Operation(summary = "分页查询菜单列表")
    @IgnoreDataScope
    @SaCheckPermission("system:menu:page")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "分页查询菜单列表")
    public Results<List<MenuEntity>> selectMenuList(MenuRequest menuRequest){
        List<MenuEntity> menuResponses = menuService.selectMenuList(menuRequest);
        return Results.success(menuResponses);
    }


    /**
     * 根据菜单编号获取详细信息
     */
    @GetMapping(value = "/{menuId}")
    @Operation(summary = "根据菜单编号获取详细信息")
    @IgnoreDataScope
    @SaCheckPermission("system:menu:query")
    @OperLog(operType = OperTypeEnum.QUERY, desc = "根据菜单ID获取详细信息")
    public Results<MenuEntity> getInfo(@PathVariable Long menuId) {
        return Results.success(menuService.selectMenuById(menuId));
    }


    /**
     * 保存菜单信息
     */
    @PostMapping(value = "/save")
    @Operation(summary = "保存菜单信息")
    @SaCheckPermission("system:menu:save")
    @OperLog(operType = OperTypeEnum.ADD, desc = "新增菜单")
    public Results<?> save(@RequestBody MenuEntity menuEntity) {
        int count = menuService.save(menuEntity);
        return Results.success(count);
    }

    /**
     * 更新菜单信息
     */
    @PutMapping(value = "/update")
    @Operation(summary = "保存菜单信息")
    @SaCheckPermission("system:menu:update")
    @OperLog(operType = OperTypeEnum.EDIT, desc = "修改菜单")
    public Results<?> update(@RequestBody MenuEntity menuEntity) {
        int count = menuService.update(menuEntity);
        return Results.success(count);
    }


    /**
     * 删除菜单
     */
    @DeleteMapping("/{menuId}")
    @Operation(summary = "删除菜单")
    @SaCheckPermission("system:menu:delete")
    @OperLog(operType = OperTypeEnum.DELETE, desc = "删除菜单")
    public Results<?> remove(@PathVariable("menuId") Long menuId) {
        return Results.success(menuService.deleteMenuById(menuId));
    }


    /**
     * 获取菜单下拉树列表
     */
    @GetMapping("/treeSelect")
    public Results<List<MenuTreeSelect>> treeSelect(MenuRequest request) {
        List<MenuEntity> menus = menuService.selectMenuList(request);
        return Results.success(menuService.buildMenuTreeSelect(menus));
    }

    /**
     * 获取菜单下拉树列表
     */
    @GetMapping("/treeSelect/role")
    public Results<?> treeSelectByRoleId(@RequestParam Long roleId) {
        Map<String,Object> resultMap = menuService.treeSelectByRoleId(roleId);
        return Results.success(resultMap);
    }

    /**
     * 保存菜单信息
     */
    @PostMapping(value = "/click")
    @Operation(summary = "前端菜单埋点上报")
    public Results<?> reportMenuClick(@RequestBody MenuEntity menuRequest) {
       menuService.reportMenuClick(menuRequest);
        return Results.success();
    }

    /**
     * 保存菜单信息
     */
    @GetMapping(value = "/rank")
    @Operation(summary = "获取菜单点击排名（前N名）")
    public Results<List<MenuResponse>> getMenuClickRank() {
        return Results.success(menuService.getMenuClickRank());
    }
}
