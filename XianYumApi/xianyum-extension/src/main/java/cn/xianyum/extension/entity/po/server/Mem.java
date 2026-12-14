package cn.xianyum.extension.entity.po.server;


import cn.xianyum.common.utils.ArithUtils;

/**
 * 內存相关信息
 * @author zhangwei
 * @date 2019/4/1 10:46
 */
public class Mem {

    /**
     * 内存总量
     */
    private double total;

    /**
     * 已用内存
     */
    private double used;

    /**
     * 剩余内存
     */
    private double free;

    /**
     * 交换区（Swap）总量
     */
    private double swapTotal;

    /**
     * 交换区（Swap）已用
     */
    private double swapUsed;

    /**
     * 交换区（Swap）剩余
     */
    private double swapFree;

    public double getTotal()
    {
        return ArithUtils.div(total, (1024 * 1024 * 1024), 2);
    }

    public void setTotal(long total)
    {
        this.total = total;
    }

    public double getUsed()
    {
        return ArithUtils.div(used, (1024 * 1024 * 1024), 2);
    }

    public void setUsed(long used)
    {
        this.used = used;
    }

    public double getFree()
    {
        return ArithUtils.div(free, (1024 * 1024 * 1024), 2);
    }

    public void setFree(long free)
    {
        this.free = free;
    }

    public double getUsage()
    {
        return ArithUtils.mul(ArithUtils.div(used, total, 4), 100);
    }

    /**
     * 获取交换区总量
     *
     * @return 交换区总量（GB，保留两位小数）
     */
    public double getSwapTotal()
    {
        return ArithUtils.div(swapTotal, (1024 * 1024 * 1024), 2);
    }

    /**
     * 设置交换区总量
     *
     * @param swapTotal 交换区总量（字节）
     */
    public void setSwapTotal(long swapTotal)
    {
        this.swapTotal = swapTotal;
    }

    /**
     * 获取交换区已用大小
     *
     * @return 交换区已用大小（GB，保留两位小数）
     */
    public double getSwapUsed()
    {
        return ArithUtils.div(swapUsed, (1024 * 1024 * 1024), 2);
    }

    /**
     * 设置交换区已用大小
     *
     * @param swapUsed 交换区已用大小（字节）
     */
    public void setSwapUsed(long swapUsed)
    {
        this.swapUsed = swapUsed;
    }

    /**
     * 获取交换区剩余大小
     *
     * @return 交换区剩余大小（GB，保留两位小数）
     */
    public double getSwapFree()
    {
        return ArithUtils.div(swapFree, (1024 * 1024 * 1024), 2);
    }

    /**
     * 设置交换区剩余大小
     *
     * @param swapFree 交换区剩余大小（字节）
     */
    public void setSwapFree(long swapFree)
    {
        this.swapFree = swapFree;
    }

    /**
     * 获取交换区使用率
     *
     * @return 交换区使用率（百分比，未启用交换区时返回0）
     */
    public double getSwapUsage()
    {
        if (swapTotal <= 0)
        {
            return 0;
        }
        return ArithUtils.mul(ArithUtils.div(swapUsed, swapTotal, 4), 100);
    }
}
