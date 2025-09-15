package com.seeyon.apps.kkTaskTimer.task;


import com.seeyon.apps.kkSupplier.utils.ApiHelper;
import com.seeyon.apps.kkTaskTimer.manager.KkTaskTimerManager;
import com.seeyon.ctp.common.AppContext;
import com.seeyon.ctp.common.quartz.QuartzJob;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * @author ning0
 **/

@Component("kkTaskTimerTasks")
public class KkTaskTimerTasks implements QuartzJob {

    private static final Log logger = LogFactory.getLog(KkTaskTimerTasks.class);
    private KkTaskTimerManager kkTaskTimerManager = (KkTaskTimerManager) AppContext.getBean("kkTaskTimerManager");

    @Override
    public void execute(Map<String, String> map) {
        logger.info("#kklog-------【KKTaskTimerTasks】：定时任务开始执行");
        long startTime = System.currentTimeMillis();
        try {
            Map<String, Object> params = new HashMap<>();
            Map<String, Object> data = new HashMap<>();

            // 获取当前时间和昨天时间
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime yesterday = now.minus(1, ChronoUnit.DAYS);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
            String formattedYesterday = yesterday.format(formatter);
            logger.info("#kklog-------【KKTaskTimerTasks】：查询时间范围为 " + formattedYesterday + " 至 " + now.format(formatter));

            // 构建查询参数
            data.put("FormId", "WB_BankDetail");
            data.put("FieldKeys", "FDocumentStatus,FForbidStatus,FName,FNumber,FModifierId,FCreatorId,FCreateDate,FModifyDate,FDescription,FBankAddress,FSyncDate,FProvince,FCity,FDistrict,FCountry,FBankTypeRec,FDistrictCode,FIsOverTime");
            String filterString = "FModifyDate > '" + formattedYesterday + "'";
            data.put("FilterString", filterString);
            data.put("OrderString", "");
            data.put("TopRowCount", 0);
            data.put("StartRow", 0);
            data.put("Limit", 0);
            data.put("SubSystemId", "");
            params.put("data", data);

            logger.info("#kklog-------【KKTaskTimerTasks】：准备调用executeBillQuery，参数：" + params);
            String res = ApiHelper.executeBillQuery(params);
            logger.info("#kklog-------【KKTaskTimerTasks】：executeBillQuery返回结果长度：" + (res != null ? res.length() : 0));

            kkTaskTimerManager.executeBillInsert(res, filterString);
            long endTime = System.currentTimeMillis();
            logger.info("#kklog-------【KKTaskTimerTasks】：定时任务执行完成，耗时：" + (endTime - startTime) + "ms");
        } catch (Exception e) {
            long endTime = System.currentTimeMillis();
            logger.info("#kklog-------【KKTaskTimerTasks】：定时任务执行异常，耗时：" + (endTime - startTime) + "ms", e);
        }
    }
}
