package cn.xianyum.system.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.xianyum.common.enums.YesOrNoEnum;
import cn.xianyum.common.service.UserQueryService;
import cn.xianyum.system.dao.UserMapper;
import cn.xianyum.system.dao.UserRoleMapper;
import cn.xianyum.system.entity.po.UserEntity;
import cn.xianyum.system.entity.po.UserRoleEntity;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 用户查询端口实现
 */
@Service
public class UserQueryServiceImpl implements UserQueryService {

    @Autowired
    private UserRoleMapper userRoleMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public List<String> selectUserIdsByRoleId(Long roleId) {
        if (roleId == null) {
            return Collections.emptyList();
        }
        List<String> roleUserIds = userRoleMapper.selectList(Wrappers.<UserRoleEntity>lambdaQuery()
                        .select(UserRoleEntity::getUserId)
                        .eq(UserRoleEntity::getRoleId, roleId))
                .stream()
                .map(UserRoleEntity::getUserId)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (roleUserIds.isEmpty()) {
            return Collections.emptyList();
        }
        return userMapper.selectList(Wrappers.<UserEntity>lambdaQuery()
                        .select(UserEntity::getId)
                        .in(UserEntity::getId, roleUserIds)
                        .eq(UserEntity::getDelTag, YesOrNoEnum.YES.getStatus())
                        .eq(UserEntity::getStatus, YesOrNoEnum.YES.getStatus()))
                .stream()
                .map(UserEntity::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    @Override
    public List<String> selectAllEnabledUserIds() {
        return userMapper.selectList(Wrappers.<UserEntity>lambdaQuery()
                        .select(UserEntity::getId)
                        .eq(UserEntity::getDelTag, YesOrNoEnum.YES.getStatus())
                        .eq(UserEntity::getStatus, YesOrNoEnum.YES.getStatus()))
                .stream()
                .map(UserEntity::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }
}
