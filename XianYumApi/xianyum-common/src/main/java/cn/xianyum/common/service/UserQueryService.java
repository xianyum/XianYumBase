package cn.xianyum.common.service;

import java.util.List;

/**
 * 用户查询端口
 *
 * <p>为其他模块提供只读用户查询能力，避免跨模块直接依赖 system 的 DAO。</p>
 */
public interface UserQueryService {

    /**
     * 查询角色下未删除且启用的用户ID
     *
     * @param roleId 角色ID
     * @return 用户ID列表
     */
    List<String> selectUserIdsByRoleId(Long roleId);

    /**
     * 查询全部未删除且启用的用户ID
     *
     * @return 用户ID列表
     */
    List<String> selectAllEnabledUserIds();
}
