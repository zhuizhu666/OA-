package com.seeyon.apps.kkTaskTimer.manager;

import com.seeyon.ctp.util.annotation.AjaxAccess;

import java.util.Map;

/**
 * @author ning0
 **/

public interface KkTaskTimerManager {

    /**
     * 初始化定时任务管理器
     * 用于启动时初始化相关配置和任务调度
     */
    void init();

    /**
     * 执行定时任务
     *
     * @param map 包含任务执行所需参数的映射
     * @return 任务执行结果的映射
     */
    @AjaxAccess
    Map<String, Object> taskExecute(Map<String, Object> map);

    /**
     * 执行插入操作
     *
     * @param content      单据内容
     * @param filterString 过滤条件字符串
     */
    void executeBillInsert(String content, String filterString);
}

