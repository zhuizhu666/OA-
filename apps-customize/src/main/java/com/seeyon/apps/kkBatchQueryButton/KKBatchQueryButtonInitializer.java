package com.seeyon.apps.kkBatchQueryButton;

import com.seeyon.apps.kkBatchQueryButton.KKBatchQueryButtonInitializer;
import com.seeyon.ctp.common.AbstractSystemInitializer;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

public class KKBatchQueryButtonInitializer extends AbstractSystemInitializer {
    private static final Log logger = LogFactory.getLog(KKBatchQueryButtonInitializer.class);

    @Override
    public void initialize() {
        logger.info("KKBatchQueryButtonInitializer初始化...............");
    }

    @Override
    public void destroy() {
        logger.info("KKBatchQueryButtonInitializer销毁...............");
    }
}
