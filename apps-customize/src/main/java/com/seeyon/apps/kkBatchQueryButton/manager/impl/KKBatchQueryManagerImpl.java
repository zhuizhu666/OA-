package com.seeyon.apps.kkBatchQueryButton.manager.impl;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.seeyon.apps.collaboration.manager.ColManager;
import com.seeyon.apps.kkBatchQueryButton.manager.KKBatchQueryManager;
import com.seeyon.apps.mplus.api.MplusApi;
import com.seeyon.cap4.bizportalold.util.HttpClientUtil;
import com.seeyon.cap4.form.api.FormApi4Cap4;
import com.seeyon.cap4.form.bean.FormBean;
import com.seeyon.cap4.form.bean.FormDataMasterBean;
import com.seeyon.cap4.form.bean.FormFieldBean;
import com.seeyon.cap4.form.modules.engin.base.formData.CAP4FormDataManager;
import com.seeyon.cap4.form.service.CAP4FormManager;
import com.seeyon.ctp.common.AppContext;
import com.seeyon.ctp.common.exceptions.BusinessException;
import com.seeyon.ctp.common.log.CtpLogFactory;
import com.seeyon.ctp.util.StringUtil;
import com.seeyon.ctp.util.annotation.AjaxAccess;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.logging.Log;
import org.springframework.stereotype.Component;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component("kkBatchQueryManager")
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonSerialize(using = com.fasterxml.jackson.databind.ser.std.ToStringSerializer.class)
public class KKBatchQueryManagerImpl implements KKBatchQueryManager {
    private static final Log logger = CtpLogFactory.getLog(KKBatchQueryManagerImpl.class);
    private ColManager colManager;
    @JsonIgnore
    private FormApi4Cap4 formApi4Cap4 = (FormApi4Cap4) AppContext.getBean("formApi4Cap4");
    @JsonIgnore
    private CAP4FormManager cap4FormManager;
    @JsonIgnore
    private CAP4FormDataManager cap4FormDataManager;

    public void setColManager(ColManager colManager) {
        this.colManager = colManager;
    }

    public void setFormApi4Cap4(FormApi4Cap4 formApi4Cap4) {
        this.formApi4Cap4 = formApi4Cap4;
    }

    public void setCap4FormManager(CAP4FormManager cap4FormManager) {
        this.cap4FormManager = cap4FormManager;
    }

    public void setCap4FormDataManager(CAP4FormDataManager cap4FormDataManager) {
        this.cap4FormDataManager = cap4FormDataManager;
    }

    /**
     * 根据表单ID列表查询表单数据
     *
     * @param map 表单ID列表
     * @return 表单数据列表
     */
    @AjaxAccess
    @Override
    public List<FormDataMasterBean> batchQueryUpdate(Map<String, Object> map) {
        Long formId = MapUtils.getLong(map, "formId");
        List<Long> rowDatas = (List) map.get("rowIds");
//        List<FormDataMasterBean> formDataList = new ArrayList<>();

        logger.info("【kkBatchQueryButton】=====开始进入batchQueryUpdate方法: ");
        FormBean formBean = formApi4Cap4.getForm(formId);
        for (Object rowDataObj : rowDatas) {
            Long rowData = Long.valueOf(rowDataObj.toString());
            try {
                FormDataMasterBean masterDataBean = formApi4Cap4.getSessioMasterDataBean(rowData);
                if (masterDataBean == null) {
                    logger.info("【kkBatchQueryButton】找不到表单数据，rowData: ");
                    // 获取表单数据
                    masterDataBean = formApi4Cap4.findDataById(rowData, formBean, null);
                    logger.info("【kkBatchQueryButton】=====开始进入循环: ");
                }
                Object keyword = masterDataBean.getFieldValue(formBean.getFieldBeanByDisplay("企业名称").getName());
                logger.info("【kkBatchQueryButton】=====执行完了获取字段信息: ");
                // 发送请求并获取响应
                logger.info("【kkBatchQueryButton】=====准备发送请求: ");
                Map data = getBusinessQueryInfo(String.valueOf(keyword), "1", true);
                logger.info("【kkBatchQueryButton】=====解析响应数据: ");

                if (data != null) {
                    // 提取需要保存到表单的字段信息
                    Map contact = MapUtils.getMap(data, "contact");
                    String enterpriseId = MapUtils.getString(data, "id");
                    logger.info("【kkBatchQueryButton】提取需要保存到表单的字段信息成功"+enterpriseId);
                    String registrationNumber = MapUtils.getString(data, "reg_no");
                    logger.info("【kkBatchQueryButton】提取需要保存到表单的字段信息成功"+registrationNumber);
                    String enterpriseType = MapUtils.getString(data, "ind_type");
                    String actual_capi = MapUtils.getString(data, "actual_capi");
                    String usinessStartDate = MapUtils.getString(data, "start_date");
                    String businessEndDate = MapUtils.getString(data, "end_date");
//                    String businessAddress = MapUtils.getString(data, "city");
                    String businessScope = MapUtils.getString(data, "scope");
                    String org_no = MapUtils.getString(data, "org_no");
                    String businessAddress = MapUtils.getString(contact, "address");

                    logger.info("【kkBatchQueryButton】提取需要保存到表单的字段信息成功");

                    // 如果有其他字段需要更新，可以继续添加
                    if (StringUtils.isNotEmpty(enterpriseId)) {
                        masterDataBean.addFieldValue(formBean.getFieldBeanByDisplay("企业ID编号").getName(), enterpriseId);
//                        masterDataBean.addFieldValue("field0004", enterpriseId);
                        logger.info("【kkBatchQueryButton】保存到表单的字段信息成功"+enterpriseId);
                    }

                    if (StringUtils.isNotEmpty(registrationNumber)) {
                        masterDataBean.addFieldValue(formBean.getFieldBeanByDisplay("企业注册号").getName(), registrationNumber);
//                        masterDataBean.addFieldValue("field0005", registrationNumber);
                        logger.info("【kkBatchQueryButton】保存到表单的字段信息成功"+registrationNumber);
                    }

                    if (StringUtils.isNotEmpty(enterpriseType)) {
                        masterDataBean.addFieldValue(formBean.getFieldBeanByDisplay("企业类型").getName(), enterpriseType);
//                        masterDataBean.addFieldValue("field0007", enterpriseType);
                    }

                    if (StringUtils.isNotEmpty(actual_capi)) {
                        masterDataBean.addFieldValue(formBean.getFieldBeanByDisplay("实缴资本").getName(), actual_capi);
//                        masterDataBean.addFieldValue("field0008", registeredCapital);
                    }

                    if (StringUtils.isNotEmpty(usinessStartDate)) {
                        masterDataBean.addFieldValue(formBean.getFieldBeanByDisplay("营业开始日期").getName(), usinessStartDate);
//                        masterDataBean.addFieldValue("field0011", usinessStartDate);
                    }

                    if (StringUtils.isNotEmpty(businessEndDate)) {
                        masterDataBean.addFieldValue(formBean.getFieldBeanByDisplay("营业结束日期").getName(), businessEndDate);
//                        masterDataBean.addFieldValue("field0012", businessEndDate);
                    }

                    if (StringUtils.isNotEmpty(businessAddress)) {
                        masterDataBean.addFieldValue(formBean.getFieldBeanByDisplay("企业地址").getName(), businessAddress);
//                        masterDataBean.addFieldValue("field0013", businessAddress);
                    }

                    if (StringUtils.isNotEmpty(businessScope)) {
                        masterDataBean.addFieldValue(formBean.getFieldBeanByDisplay("经营范围").getName(), businessScope);
//                        masterDataBean.addFieldValue("field0014", businessScope);
                    }

                    if (StringUtils.isNotEmpty(org_no)) {
                        masterDataBean.addFieldValue(formBean.getFieldBeanByDisplay("统一社会信用代码").getName(), org_no);
//                        masterDataBean.addFieldValue("field0014", businessScope);
                    }

//                    formDataList.add(masterDataBean);
                    // 其他字段更新成功，记录关键字段信息
                    logger.info("【kkBatchQueryButton】其他字段更新成功，rowData: ");

                    // 保存更新后的表单数据
                    formApi4Cap4.saveOrUpdateFormData(masterDataBean, rowData, true);
                    logger.info("【kkBatchQueryButton】保存并更新数据成功，企业名称:");
                } else {
                    logger.info("【kkBatchQueryButton】返回数据为空:");
                }
            } catch (SQLException e) {
                throw new RuntimeException(e);
            } catch (BusinessException e) {
                throw new RuntimeException(e);
            }
            logger.info("【kkBatchQueryButton】方法执行完毕: ");
        }
        return null;
    }


    final String serviceCode = "m20000000000003002";
    private final Integer ENTERPRISE_INFO_EXACT_BUSINESS = 11;
    private final Integer ENTERPRISE_INFO_EXACT_INSTITUTION = 12;
    private final Integer ENTERPRISE_INFO_EXACT_LAW = 13;

    public Map<String, Object> getBusinessQueryInfo(String keyword, String isEnterpriseOnly, boolean isOpenMap) throws BusinessException {
        MplusApi mplusApi = (MplusApi) AppContext.getBean("mplusApi");
        String domain = mplusApi.getDomain();
        logger.info("【kkBatchQueryButton】domain获取成功: ");
        String ticket = mplusApi.getTicket(serviceCode);
        logger.info("【kkBatchQueryButton】ticket获取成功: ");
        String url = domain + "/svr/enterprise/info";
        logger.info("【kkBatchQueryButton】serviceCode =");
        logger.info("【kkBatchQueryButton】拼接url =");
        Map<String, Object> jsonObject = new HashMap<>();
        jsonObject.put("ticket", ticket);
        jsonObject.put("keyword", keyword);
        jsonObject.put("type", "1");
        jsonObject.put("parameterType", "2");
        jsonObject.put("isEnterpriseOnly", isEnterpriseOnly);
        jsonObject.put("isOpenMap", isOpenMap);
        logger.info("【kkBatchQueryButton】参数 =");
        Map<String, Object> res = HttpClientUtil.doPost(url, jsonObject);
        logger.info("【kkBatchQueryButton】1获取响应成功:");
        Map<String, Object> data = (Map<String, Object>) res.get("data");
        logger.info("【kkBatchQueryButton】获取响应成功:"+data);
        String state = res.get("code").toString();
        if (!"1000".equals(state)) {
            logger.info("【kkBatchQueryButton】状态码不正常:");
            BusinessException e = new BusinessException(res.get("msg").toString());
            logger.error(res.get("msg").toString(), e);
            throw e;
        }
        logger.info("【kkBatchQueryButton】API调用结束，响应: ");
        return data;
    }
}


