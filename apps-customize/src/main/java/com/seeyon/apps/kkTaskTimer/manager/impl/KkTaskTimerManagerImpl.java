package com.seeyon.apps.kkTaskTimer.manager.impl;


import com.seeyon.apps.kkTaskTimer.manager.KkTaskTimerManager;
import com.seeyon.apps.kkTaskTimer.utils.SqlUtil;
import com.seeyon.cap4.form.api.FormApi4Cap4;
import com.seeyon.cap4.form.bean.FormBean;
import com.seeyon.cap4.form.bean.FormDataMasterBean;
import com.seeyon.cap4.form.bean.FormFieldBean;
import com.seeyon.cap4.form.bean.FormTableBean;
import com.seeyon.cap4.form.modules.event.FormDataAfterSubmitEvent;
import com.seeyon.cap4.form.util.Enums;
import com.seeyon.ctp.common.AppContext;
import com.seeyon.ctp.common.ctpenumnew.manager.EnumManager;
import com.seeyon.ctp.common.exceptions.BusinessException;
import com.seeyon.ctp.common.po.ctpenumnew.CtpEnumItem;
import com.seeyon.ctp.common.quartz.QuartzHolder;
import com.seeyon.ctp.common.quartz.QuartzJob;
import com.seeyon.ctp.organization.bo.V3xOrgMember;
import com.seeyon.ctp.organization.manager.OrgManager;
import com.seeyon.ctp.services.CTPLocator;
import com.seeyon.ctp.util.FlipInfo;
import com.seeyon.ctp.util.ParamUtil;
import com.seeyon.ctp.util.Strings;
import com.seeyon.ctp.util.annotation.AjaxAccess;
import com.seeyon.ctp.util.annotation.ListenEvent;
import com.seeyon.ctp.util.json.JSONUtil;
import com.seeyon.v3x.services.form.FormFactory;
import com.seeyon.v3x.services.form.bean.FormExport;
import com.seeyon.v3x.services.form.bean.ValueExport;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.stereotype.Component;

import java.util.*;


/**
 * @Author: 作者
 * @Description: 描述
 * @Date: 创建于11:43 2024-04-02
 **/
@Component("kkTaskTimerManager")
public class KkTaskTimerManagerImpl implements KkTaskTimerManager {

    private static final Log logger = LogFactory.getLog(KkTaskTimerManagerImpl.class);
    private final static String TEMPLETECODE = AppContext.getSystemProperty("kkTimedTaskSharing.taskTemplateCode");
    private final static String TEMPLETECODEA = AppContext.getSystemProperty("kkTimedTaskSharing.taskTemplateCodeA");

    // jobName 前缀，以防万一，比如，定时任务表被删除了，定时任务数据被突然清空了，这里需要对任务加个前缀
    private final String prefix = "scheduledtasks-";
    private FormApi4Cap4 formApi4Cap4;
    private EnumManager enumManagerNew;
    private OrgManager orgManager;


    public OrgManager getOrgManager() {
        return orgManager;
    }

    public void setOrgManager(OrgManager orgManager) {
        this.orgManager = orgManager;
    }

    public EnumManager getEnumManagerNew() {
        return enumManagerNew;
    }

    public void setEnumManagerNew(EnumManager enumManagerNew) {
        this.enumManagerNew = enumManagerNew;
    }

    public FormApi4Cap4 getFormApi4Cap4() {
        return formApi4Cap4;
    }

    public void setFormApi4Cap4(FormApi4Cap4 formApi4Cap4) {
        this.formApi4Cap4 = formApi4Cap4;
    }

    @Override
    public void init() {
        logger.info("=================开始初始化信息定时任务");
        try {
            //获取 定时任务底表的数据信息
            FormBean formBean = null;
            logger.info("TEMPLETECODE:" + TEMPLETECODE);
            formBean = formApi4Cap4.getFormByFormCode(TEMPLETECODE);
            if (formBean == null) {
                logger.info("未找到表单编码为 " + TEMPLETECODE + " 的表单");
                return;
            }
            List<Map<String, Object>> list = SqlUtil.doQuery("select id from " + formBean.getMasterTableBean().getTableName(), null);
            if (Strings.isNotEmpty(list)) {
                logger.info("共找到 " + list.size() + " 条定时任务配置");
                for (Map<String, Object> map : list) {
                    // 捕获异常，不让个别任务异常而导致其他任务启动失败
                    try {
                        Long id = ParamUtil.getLong(map, "id");
                        FormDataMasterBean formData = formApi4Cap4.findDataById(id, formBean, null);
                        Map<String, String> fieldDisplayMap = formBean.getAllFieldDisplayMap();
                        if (formData != null) {
                            // 将定时任务bean名称
                            Object jobName = formData.getFieldValue(fieldDisplayMap.get("定时任务ID"));
                            Object beanName = formData.getFieldValue(fieldDisplayMap.get("定时任务bean名称"));
                            Object beanExecutionTime = formData.getFieldValue(fieldDisplayMap.get("设置定时任务执行时间"));
                            Object enabled = formData.getFieldValue(fieldDisplayMap.get("是否启用"));

                            logger.info("处理定时任务配置: jobName=" + jobName + ", beanName=" + beanName + ", executionTime=" + beanExecutionTime + ", enabled=" + enabled);

                            if (jobName != null && beanName != null && beanExecutionTime != null && enabled != null) {
                                //删除已有任务
                                String jobNameStr = prefix + jobName;
                                String beanNameStr = String.valueOf(beanName);
                                String beanExecutionTimeStr = String.valueOf(beanExecutionTime);
                                if (QuartzHolder.hasQuartzJob(jobNameStr)) {
                                    QuartzHolder.deleteQuartzJob(jobNameStr);
                                    logger.info("delete,jobName:" + jobNameStr + ",beanName:" + beanNameStr + ",beanExecutionTimeStr=" + beanExecutionTimeStr);
                                }
                                FormFieldBean enabledField = formBean.getFieldBeanByDisplay("是否启用");
                                CtpEnumItem cacheEnumItem = enumManagerNew.getCacheEnumItem(Long.valueOf(String.valueOf(enabled)));
                                if (cacheEnumItem != null && cacheEnumItem.getShowvalue().equals("启用")) {
                                    // 如果是停用 不进行创建，仅删除
                                    // 新建任务
                                    QuartzHolder.newCronQuartzJob(null, jobNameStr, beanExecutionTimeStr, null, null, beanNameStr, null);
                                    logger.info("create,jobName:" + jobNameStr + ",beanName:" + beanNameStr + ",beanExecutionTimeStr=" + beanExecutionTimeStr);
                                } else {
                                    logger.info("定时任务 " + jobNameStr + " 未启用，跳过创建");
                                }
                            } else {
                                logger.info("定时任务配置不完整，跳过处理。jobName=" + jobName + ", beanName=" + beanName + ", executionTime=" + beanExecutionTime + ", enabled=" + enabled);
                            }
                        } else {
                            logger.info("未找到ID为 " + id + " 的表单数据");
                        }
                    } catch (Exception e) {
                        logger.info("#任务配置读取失败#" + e.getMessage(), e);
                    }
                }
            } else {
                logger.info("未找到任何定时任务配置");
            }
            logger.info("定时任务初始化结束");
        } catch (Exception e) {
            logger.info("#定时配置读取#" + e.getMessage(), e);
        }
    }


    /**
     * @param event
     * @Description: 底表数据变更事件 保存前事件 FormDataBeforeSubmitEvent
     * 保存后事件是：FormDataAfterSubmitEvent
     * @Author: user
     * @Date: 2023/4/13 10:01
     */
    @ListenEvent(event = FormDataAfterSubmitEvent.class, async = true)
    public void getFormDataAfterSubmitEvent(FormDataAfterSubmitEvent event) throws BusinessException {
        logger.info("method:getFormDataAfterSubmitEvent start");
        FormDataMasterBean formData = (FormDataMasterBean) event.getSource();
        try {

            FormTableBean tableBean = formData.getFormTable();
            logger.info("---------------tabbleBean" + tableBean);
            FormBean formBean = formApi4Cap4.getForm(tableBean.getFormId());

            if (formBean != null && Enums.FormType.unFlowForm.getKey() == formBean.getFormType()) {
                // 如果操作的是定时任务底表
                if (formBean.getBind() != null && formBean.getBind().getFormCode().equals(TEMPLETECODE)) {
                    Map<String, String> fieldDisplayMap = formBean.getAllFieldDisplayMap();
                    // 将定时任务bean名称
                    Object jobName = formData.getFieldValue(fieldDisplayMap.get("定时任务ID"));
                    Object beanName = formData.getFieldValue(fieldDisplayMap.get("定时任务bean名称"));
                    Object beanExecutionTime = formData.getFieldValue(fieldDisplayMap.get("设置定时任务执行时间"));
                    Object enabled = formData.getFieldValue(fieldDisplayMap.get("是否启用"));
                    logger.info("定时任务配置信息：jobName=" + jobName + ",beanName=" + beanName + ",beanExecutionTime=" + beanExecutionTime + ",enabled=" + enabled);
                    if (jobName != null && beanName != null && beanExecutionTime != null && enabled != null) {
                        //删除已有任务
                        String jobNameStr = prefix + jobName;
                        String beanNameStr = String.valueOf(beanName);
                        String beanExecutionTimeStr = String.valueOf(beanExecutionTime);
                        if (QuartzHolder.hasQuartzJob(jobNameStr)) {
                            QuartzHolder.deleteQuartzJob(jobNameStr);
                            logger.info("delete,jobName:" + jobNameStr + ",beanName:" + beanNameStr + ",beanExecutionTimeStr=" + beanExecutionTimeStr);
                        }
                        FormFieldBean enabledField = formBean.getFieldBeanByDisplay("是否启用");
                        CtpEnumItem cacheEnumItem = enumManagerNew.getCacheEnumItem(Long.valueOf(String.valueOf(enabled)));
                        if (cacheEnumItem != null && cacheEnumItem.getShowvalue().equals("启用")) {
                            // 如果是停用 不进行创建，仅删除
                            // 新建任务
                            QuartzHolder.newCronQuartzJob(null, jobNameStr, beanExecutionTimeStr, null, null, beanNameStr, null);
                            logger.info("create,jobName:" + jobNameStr + ",beanName:" + beanNameStr + ",beanExecutionTimeStr=" + beanExecutionTimeStr);
                        } else {
                            logger.info("定时任务 " + jobNameStr + " 未启用，跳过创建");
                        }
                    } else {
                        logger.info("定时任务配置不完整，跳过处理。jobName=" + jobName + ", beanName=" + beanName + ", executionTime=" + beanExecutionTime + ", enabled=" + enabled);
                    }
                } else {
                    logger.info("表单不是定时任务底表，跳过处理。表单编码: " + (formBean.getBind() != null ? formBean.getBind().getFormCode() : "null"));
                }
            } else {
                logger.info("表单为空或不是非流程表单，跳过处理。formBean=" + formBean + ", formType=" + (formBean != null ? formBean.getFormType() : "null"));
            }
        } catch (Exception e) {
            logger.info("处理表单数据变更事件时发生异常: " + e.getMessage(), e);
        }
    }


    @Override
    @AjaxAccess
    public Map<String, Object> taskExecute(Map<String, Object> map) {
        logger.info("=================任务执行开始");
        Map<String, Object> returnMap = new HashMap<String, Object>();
        try {
            List rowData = (List) map.get("rowData");
            if (Strings.isNotEmpty(rowData)) {
                logger.info("rowData:" + rowData.size());
                logger.info("TEMPLETECODE:" + TEMPLETECODE);
                FormBean formBean = formApi4Cap4.getFormByFormCode(TEMPLETECODE);
                if (formBean == null) {
                    logger.info("未找到表单编码为 " + TEMPLETECODE + " 的表单");
                    returnMap.put("code", -1);
                    returnMap.put("message", "未找到指定表单");
                    return returnMap;
                }
                int successCount = 0;
                int failCount = 0;
                for (Object row : rowData) {
                    try {
                        Long dataId = Long.valueOf(row.toString());
                        logger.info("开始执行任务，dataId: " + dataId);
                        if (formBean != null) {
                            FormDataMasterBean formDataMasterBean = null;
                            formDataMasterBean = formApi4Cap4.getSessioMasterDataBean(dataId);  //从缓存中获取主表数据
                            if (formDataMasterBean == null) {
                                formDataMasterBean = formApi4Cap4.findDataById(dataId, formBean, null);
                            }
                            if (formDataMasterBean != null) {
                                FormFieldBean formFieldBean = formBean.getFieldBeanByDisplay("定时任务bean名称");
                                if (formFieldBean != null) {
                                    Object fieldValue = formDataMasterBean.getFieldValue(formFieldBean.getName());
                                    if (Strings.isNotEmpty(String.valueOf(fieldValue))) {
                                        String beanName = String.valueOf(fieldValue);
                                        logger.info("准备执行定时任务bean: " + beanName);
                                        QuartzJob bean = (QuartzJob) AppContext.getBean(beanName);
                                        bean.execute(null);
                                        successCount++;
                                        logger.info("定时任务执行成功: " + beanName);
                                    } else {
                                        logger.info("定时任务bean名称为空，dataId: " + dataId);
                                        failCount++;
                                    }
                                } else {
                                    logger.info("未找到'定时任务bean名称'字段，dataId: " + dataId);
                                    failCount++;
                                }
                            } else {
                                logger.info("未找到表单数据，dataId: " + dataId);
                                failCount++;
                            }
                        } else {
                            logger.info("表单bean为空");
                            failCount++;
                        }
                    } catch (Exception e) {
                        logger.info("执行单条任务时发生异常: " + e.getMessage(), e);
                        failCount++;
                    }
                }
                logger.info("任务执行完成，成功: " + successCount + " 条，失败: " + failCount + " 条");
            } else {
                logger.info("rowData为空，无任务需要执行");
            }
            returnMap.put("code", 0);
            returnMap.put("message", "任务执行完成");
        } catch (Exception e) {
            logger.info("任务执行过程中发生异常: " + e.getMessage(), e);
            returnMap.put("code", -1);
            returnMap.put("message", "任务执行异常: " + e.getMessage());
        }
        return returnMap;
    }

    @Override
    public void executeBillInsert(String content, String filterString) {
        logger.info("开始执行executeBillInsert方法，content长度: " + (content != null ? content.length() : 0) + ", filterString: " + filterString);
        // 1. 解析传入的JSON字符串为JSONArray
        List<List<String>> list = JSONUtil.parseJSONString(content, List.class);
        logger.info("解析JSON完成，共 " + list.size() + " 条数据");

        // 遍历JSONArray中的每一行数据
        for (int i = 0; i < list.size(); i++) {
            List<String> row = list.get(i);
            logger.info("开始处理第 " + (i + 1) + " 条数据");
            try {
                // 根据表单编码获取对应的表单定义
                FormBean formBean = formApi4Cap4.getFormByFormCode(TEMPLETECODEA);
                if (formBean != null) {
                    // 获取表单工厂实例，用于后续的数据导入或更新操作
                    FormFactory formFactory = CTPLocator.getInstance().lookup(FormFactory.class);

                    // 创建表单导出对象，用于封装要保存的数据
                    FormExport formExport = new FormExport();
                    List<ValueExport> mainValues = new ArrayList<>(); // 存储表单字段值

                    // 设置各个字段的值
                    mainValues.add(setValue("业务对象表单Id", "WB_BankDetail"));
                    mainValues.add(setValue("JSON格式数据", ""));
                    mainValues.add(setValue("需查询的字段key集合", ""));
                    mainValues.add(setValue("过滤条件", filterString));
                    mainValues.add(setValue("排序字段", ""));
                    mainValues.add(setValue("开始行索引", "0"));
                    mainValues.add(setValue("最大行数", String.valueOf(list.size())));

                    // 从当前行中提取并设置具体的业务字段值
                    mainValues.add(setValue("数据状态", String.valueOf(row.get(0))));
                    mainValues.add(setValue("禁用状态", String.valueOf(row.get(1))));
                    mainValues.add(setValue("银行名称", String.valueOf(row.get(2))));
                    mainValues.add(setValue("联行号", String.valueOf(row.get(3))));
                    mainValues.add(setValue("修改人", String.valueOf(row.get(4))));
                    mainValues.add(setValue("创建人-主表", String.valueOf(row.get(5))));
                    mainValues.add(setValue("创建日期", String.valueOf(row.get(6))));
                    mainValues.add(setValue("修改日期", String.valueOf(row.get(7))));
                    mainValues.add(setValue("备注", String.valueOf(row.get(8))));
                    mainValues.add(setValue("银行地址", String.valueOf(row.get(9))));
                    mainValues.add(setValue("同步时间", String.valueOf(row.get(10))));
                    mainValues.add(setValue("省", String.valueOf(row.get(11))));
                    mainValues.add(setValue("城市", String.valueOf(row.get(12))));
                    mainValues.add(setValue("地区", String.valueOf(row.get(13))));
                    mainValues.add(setValue("国别", String.valueOf(row.get(14))));
                    mainValues.add(setValue("银行", String.valueOf(row.get(15))));
                    mainValues.add(setValue("地区码", String.valueOf(row.get(16))));
                    mainValues.add(setValue("疑似过期", String.valueOf(row.get(17))));

                    // 将字段值列表设置到表单导出对象中
                    formExport.setValues(mainValues);

                    // 准备查询条件，根据联行号查找是否已存在相同记录
                    FormFieldBean YLH = formBean.getFieldBeanByDisplay("联行号");
                    Map<String, Object> queryMap = new HashMap<>();
                    queryMap.put(YLH.getName(), row.get(3).toString());

                    // 查询是否存在相同的联行号记录
                    List<FormDataMasterBean> existingDataList = formApi4Cap4.findMasterDataList(new FlipInfo(), formBean, null, queryMap);
                    logger.info("查询到 " + (existingDataList != null ? existingDataList.size() : 0) + " 条相同联行号的记录");

                    // 获取表单创建者信息
                    V3xOrgMember creator = orgManager.getMemberById(formBean.getCreatorId());

                    if (existingDataList != null && !existingDataList.isEmpty()) {
                        // 如果存在相同记录，则执行更新操作
                        FormDataMasterBean existingData = existingDataList.get(0);
                        Long updatedId = formFactory.updateBusinessFormData(existingData.getId(), creator.getLoginName(), TEMPLETECODEA, formExport);
                        logger.info("更新日志底表成功，ID: " + updatedId);
                    } else {
                        // 如果不存在相同记录，并且表单创建者ID不为空，则执行新增操作
                        if (Objects.nonNull(formBean.getCreatorId())) {
                            Map<String, Object> attachmentMountMap = new HashMap<>();
                            String[] condition = {};
                            Long insertedId = formFactory.importBusinessForm(creator.getLoginName(), TEMPLETECODEA, formExport, condition, attachmentMountMap);
                            logger.info("新增日志底表成功，ID: " + insertedId);
                        } else {
                            logger.info("表单创建者ID为空，无法执行新增操作");
                        }
                    }
                } else {
                    logger.info("未找到表单编码为 " + TEMPLETECODEA + " 的表单定义");
                }
            } catch (Exception e) {
                logger.info("处理日志底表数据时发生异常: " + e.getMessage(), e);
            }
        }
        logger.info("executeBillInsert方法执行完成");
    }


    private ValueExport setValue(String displayName, String value) {
        ValueExport valueExport = new ValueExport();
        valueExport.setDisplayName(displayName);
        valueExport.setValue(value);
        return valueExport;
    }
}

