package cn.xianyum.message.service;

/**
 * 消息幂等服务
 *
 * @author xianyum
 * @date: 2026-12-23
 */
public interface MsgIdempotencyService {

    /**
     * 构建幂等键
     *
     * @param eventCode       事件编码
     * @param bizType         业务类型
     * @param bizId           业务主键
     * @param receiverScope   收件人范围
     * @param explicitIdemKey 业务显式幂等键
     * @return 幂等键，无法幂等时返回 null
     */
    String buildIdemKey(String eventCode, String bizType, String bizId, String receiverScope, String explicitIdemKey);

    /**
     * 按幂等键查询消息ID
     *
     * @param idemKey 幂等键
     * @return 消息ID，不存在返回 null
     */
    String findMessageIdByIdemKey(String idemKey);

    /**
     * 在独立事务中按幂等键查询消息ID，用于唯一键冲突后的兜底查询
     * （避免当前事务快照读不到并发事务已提交的记录）
     *
     * @param idemKey 幂等键
     * @return 消息ID，不存在返回 null
     */
    String findCommittedMessageIdByIdemKey(String idemKey);
}
