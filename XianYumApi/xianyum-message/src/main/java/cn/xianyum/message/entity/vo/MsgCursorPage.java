package cn.xianyum.message.entity.vo;

import lombok.Data;

import java.util.List;

/**
 * 游标分页结果
 *
 * @param <T> 列表元素类型
 *
 * @author xianyum
 * @date: 2026-12-23
 */
@Data
public class MsgCursorPage<T> {

    /** 当前页数据 */
    private List<T> list;

    /** 下一页游标，无更多数据时为 null */
    private String nextCursor;

    /** 是否还有更多数据 */
    private boolean hasMore;
}
