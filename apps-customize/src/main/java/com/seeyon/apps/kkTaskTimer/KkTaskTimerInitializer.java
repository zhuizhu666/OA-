package com.seeyon.apps.kkTaskTimer;


import com.seeyon.apps.kkTaskTimer.manager.KkTaskTimerManager;
import com.seeyon.ctp.common.AbstractSystemInitializer;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.stereotype.Component;

import javax.inject.Inject;

/**
 * @author ning0
 **/

@Component("kkTaskTimerInitializer")
public class KkTaskTimerInitializer extends AbstractSystemInitializer {


    private static final Log logger = LogFactory.getLog(KkTaskTimerInitializer.class);

    @Inject
    private KkTaskTimerManager kkTaskTimerManager;

    @Override
    public void initialize() {
        logger.info("#客开日志-------------------start 【initialize】：KKBasicInfoTaskManager 初始化开始...");
        kkTaskTimerManager.init();
        logger.info("#客开日志-------------------end【initialize】：KKBasicInfoTaskManager 初始化成功...");
    }

    @Override
    public void destroy() {
        logger.info("#客开日志-------------------end【initialize】：KKBasicInfoTaskManager...");
    }


}