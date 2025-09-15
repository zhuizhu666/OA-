package com.seeyon.apps.kkSupplier.event;

import com.seeyon.apps.collaboration.manager.ColManager;
import com.seeyon.apps.collaboration.po.ColSummary;
import com.seeyon.apps.kkSupplier.utils.ApiHelper;
import com.seeyon.cap4.form.api.FormApi4Cap4;
import com.seeyon.cap4.form.bean.FormBean;
import com.seeyon.cap4.form.bean.FormDataMasterBean;
import com.seeyon.cap4.form.bean.FormDataSubBean;
import com.seeyon.cap4.form.bean.FormTableBean;
import com.seeyon.ctp.common.AppContext;
import com.seeyon.ctp.common.constants.ApplicationCategoryEnum;
import com.seeyon.ctp.common.exceptions.BusinessException;
import com.seeyon.ctp.common.log.CtpLogFactory;
import com.seeyon.ctp.workflow.event.AbstractWorkflowEvent;
import com.seeyon.ctp.workflow.event.WorkflowEventData;
import com.seeyon.ctp.workflow.event.WorkflowEventResult;
import org.apache.commons.logging.Log;

import java.sql.SQLException;
import java.util.*;

/**
 * 供应商流程结束事件处理类
 * 当供应商相关流程结束时，触发该事件，将数据推送到外部系统
 */
public class KkProcessEndEvent extends AbstractWorkflowEvent {

    private final Log LOGGER = CtpLogFactory.getLog(KkProcessEndEvent.class);

    // 协同管理器，用于获取协同摘要信息
    private final ColManager colManager = (ColManager) AppContext.getBean("colManager");
    // 表单API，用于获取和操作表单数据
    private final FormApi4Cap4 formApi4Cap4 = (FormApi4Cap4) AppContext.getBean("formApi4Cap4");


    /**
     * 获取事件ID
     *
     * @return 事件ID
     */
    @Override
    public String getId() {
        return "kkProcessEndEvent";
    }

    /**
     * 获取事件标签
     *
     * @return 事件标签
     */
    @Override
    public String getLabel() {
        return "处理前推送供应商数据";
    }

    /**
     * 获取应用名称
     *
     * @return 应用名称枚举
     */
    @Override
    public ApplicationCategoryEnum getAppName() {
        return ApplicationCategoryEnum.form;
    }


    /**
     * 节点处理前事件
     * 在工作项完成前触发，用于推送供应商数据到外部系统
     */
    @Override
 public WorkflowEventResult onBeforeFinishWorkitem(WorkflowEventData data1) {
        LOGGER.info("onBeforeFinishWorkitem处理前事件开始执行");
        try {
            // 获取协同摘要信息
            ColSummary summary = colManager.getColSummaryById(data1.getSummaryId());
            if (summary != null) {
                LOGGER.info("获取summaryId成功:" + summary.getId());
                // 获取表单信息
                FormBean formBean = formApi4Cap4.getForm(summary.getFormAppid());
                LOGGER.info("获取表单信息成功，formAppid: " + summary.getFormAppid());
                // 获取表单数据
                Long masterId = summary.getFormRecordid();
                FormDataMasterBean formDataMasterBean = formApi4Cap4.getSessioMasterDataBean(masterId);
                if (formDataMasterBean == null) {
                    formDataMasterBean = formApi4Cap4.findDataById(masterId, formBean, null);
                }
                LOGGER.info("获取表单数据成功，masterId: " + masterId);

                // 构建请求参数
                Map<String, Object> requestParams = buildRequestParams(formBean, formDataMasterBean);
                LOGGER.info("构建请求参数完成");

                // 调用API保存数据
                LOGGER.info("准备调用save接口，请求参数:" + requestParams);
                String saveRes = ApiHelper.save(requestParams);
                LOGGER.info("save接口返回结果:" + saveRes);
                if (saveRes.contains("\"" + "IsSuccess" + "\"" + ":true")) {
                    LOGGER.info("保存数据成功");
                } else {
                    LOGGER.info("保存数据失败");
                    return new WorkflowEventResult("保存数据失败");
                }
            } else {
                LOGGER.info("未找到对应的协同摘要信息，summaryId: " + data1.getSummaryId());
            }
        } catch (BusinessException e) {
            LOGGER.info("获取表单信息异常", e);
            throw new RuntimeException(e);
        } catch (SQLException e) {
            LOGGER.info("数据库操作异常", e);
            throw new RuntimeException(e);
        } catch (Exception e) {
            LOGGER.info("处理流程结束事件时发生未知异常", e);
            throw new RuntimeException(e);
        }
        LOGGER.info("onBeforeFinishWorkitem处理前事件执行结束");
        return null;
    }


    /**
     * 节点处理完成事件
     * 在工作项完成后触发，用于更新表单数据状态
     */
    @Override
    public void onFinishWorkitem(WorkflowEventData data) {
        LOGGER.info("onFinishWorkitem节点处理完成事件开始执行");
        ColSummary summary = null;
        try {
            summary = colManager.getColSummaryById(data.getSummaryId());
            if (summary != null) {
                LOGGER.info("获取summaryId成功:" + summary.getId());
                // 获取表单信息
                FormBean formBean = formApi4Cap4.getForm(summary.getFormAppid());
                LOGGER.info("获取表单信息成功，formAppid: " + summary.getFormAppid());
                // 获取表单数据
                Long masterId = summary.getFormRecordid();
                FormDataMasterBean formDataMasterBean = formApi4Cap4.getSessioMasterDataBean(masterId);
                if (formDataMasterBean == null) {
                    formDataMasterBean = formApi4Cap4.findDataById(masterId, formBean, null);
                }
                LOGGER.info("获取表单数据成功，masterId: " + masterId);
                // 保存数据
                formApi4Cap4.saveOrUpdateFormData(formDataMasterBean, formBean.getId(), true);
                LOGGER.info("表单数据保存成功");

            } else {
                LOGGER.info("未找到对应的协同摘要信息，summaryId: " + data.getSummaryId());
            }
        } catch (BusinessException e) {
            LOGGER.info("获取表单信息异常", e);
            throw new RuntimeException(e);
        } catch (SQLException e) {
            LOGGER.info("数据库操作异常", e);
            throw new RuntimeException(e);
        }
        LOGGER.info("onFinishWorkitem节点处理完成事件执行结束");

    }

    /**
     * 构建请求参数
     * 从表单数据中提取所需字段，构建符合外部系统要求的请求参数
     *
     * @param formBean           表单Bean
     * @param formDataMasterBean 主表数据Bean
     * @return 请求参数Map
     * @throws BusinessException 业务异常
     */
    private Map<String, Object> buildRequestParams(FormBean formBean, FormDataMasterBean formDataMasterBean) throws
            BusinessException {
        LOGGER.info("开始构建请求参数");
        // 业务对象表单Id
        Object formId = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("业务对象表单Id").getName());
        LOGGER.info("业务对象表单Id: " + formId);
        // 是否验证基础资料有效性
        Object isBaseDataValid = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("是否验证基础资料有效性").getName());
        LOGGER.info("是否验证基础资料有效性: " + isBaseDataValid);
        // 供应商主键
        Object supplierPrimaryKey = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("供应商主键").getName());
        LOGGER.info("供应商主键: " + supplierPrimaryKey);
        // 使用组织
        Object usingOrganization = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("使用组织").getName());
        LOGGER.info("使用组织: " + usingOrganization);
        // 供应商分组
        Object supplierGroup = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("供应商分组").getName());
        LOGGER.info("供应商分组: " + supplierGroup);
        // 电子邮箱
        Object email = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("电子邮箱").getName());
        LOGGER.info("电子邮箱: " + email);
        // 结算币别
        Object settlementCurrency = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("结算币别").getName());
        LOGGER.info("结算币别: " + settlementCurrency);
        // 单次预付额度
        Object singlePrepaymentLimit = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("单次预付额度").getName());
        LOGGER.info("单次预付额度: " + singlePrepaymentLimit);
        // 发票类型
        Object invoiceType = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("发票类型").getName());
        LOGGER.info("发票类型: " + invoiceType);
        // 创建组织
        Object creatingOrganization = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("创建组织").getName());
        LOGGER.info("创建组织: " + creatingOrganization);
        // 名称
        Object name = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("名称").getName());
        LOGGER.info("名称: " + name);
        // 集团供应商
        Object groupSupplier = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("集团供应商").getName());
        LOGGER.info("集团供应商: " + groupSupplier);
        // 付款条件
        Object paymentTerms = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("付款条件").getName());
        LOGGER.info("付款条件: " + paymentTerms);
        // 税分类
        Object taxClassification = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("税分类").getName());
        LOGGER.info("税分类: " + taxClassification);
        // 默认税率
        Object defaultTaxRate = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("默认税率").getName());
        LOGGER.info("默认税率: " + defaultTaxRate);
        // 编码
        Object encoding = formDataMasterBean.getFieldValue(formBean.getFieldBeanByDisplay("编码").getName());
        LOGGER.info("编码: " + encoding);
        Map<String, Object> requestParams = new HashMap<>();
        requestParams.put("formid", formId);

        Map<String, Object> data = new HashMap<>();
        data.put("IsVerifyBaseDataField", isBaseDataValid);

        Map<String, Object> model = new HashMap<>();
        model.put("FSupplierId", supplierPrimaryKey);
        model.put("FCreateOrgId", Collections.singletonMap("FNumber", creatingOrganization));
        // 编码（自己传）
        model.put("FNumber", encoding);
        model.put("FUseOrgId", Collections.singletonMap("FNumber", usingOrganization));
        // 名称 (必填项)
        model.put("FName", name);

        model.put("FGroup", Collections.singletonMap("FNumber", supplierGroup));
        model.put("FISGROUP", groupSupplier);
        model.put("F_weim_Email", email);

        Map<String, Object> fFinanceInfo = new HashMap<>();
        fFinanceInfo.put("FPayCurrencyId", Collections.singletonMap("FNumber", settlementCurrency));
        fFinanceInfo.put("FPayCondition", Collections.singletonMap("FNumber", paymentTerms));
        fFinanceInfo.put("FPayAdvanceAmount", singlePrepaymentLimit);
        fFinanceInfo.put("FTaxType", Collections.singletonMap("FNumber", taxClassification));
        fFinanceInfo.put("FInvoiceType", invoiceType);
        fFinanceInfo.put("FTaxRateId", Collections.singletonMap("FNUMBER", defaultTaxRate));
        model.put("FFinanceInfo", fFinanceInfo);
        LOGGER.info("财务信息构建完成");

        List<Map<String, Object>> fBankInfo = new ArrayList<>();

        // 获取子表信息
        List<FormTableBean> subTableBeanList = formBean.getSubTableBean();
        if (subTableBeanList != null && !subTableBeanList.isEmpty()) {
            FormTableBean subTableBean = subTableBeanList.get(0);
            List<FormDataSubBean> subData = formDataMasterBean.getSubData(subTableBean.getTableName());
            LOGGER.info("获取子表数据数量: " + subData.size());
            for (FormDataSubBean subDatum : subData) {
                // 构建银行信息
                Map<String, Object> bankInfoItem = buildBankInfo(subTableBean, subDatum);
                fBankInfo.add(bankInfoItem);
            }
            LOGGER.info("获取子表数据:" + subData);
        } else {
            LOGGER.info("未找到子表信息");
        }
        model.put("FBankInfo", fBankInfo);
        data.put("Model", model);
        requestParams.put("data", data);

        LOGGER.info("请求参数构建完成");
        return requestParams;
    }

    /**
     * 构建银行信息
     * 从子表数据中提取银行相关信息，构建银行信息对象
     *
     * @param subTableBean 子表Bean
     * @param subDatum     子表数据
     * @return 银行信息Map
     */
    private Map<String, Object> buildBankInfo(FormTableBean subTableBean, FormDataSubBean subDatum) {
        LOGGER.info("开始构建银行信息");
        // 1. 银行信息实体主键
        Object entityPrimaryKey = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("银行信息实体主键").getName());
        LOGGER.info("银行信息实体主键: " + entityPrimaryKey);
        // 2. 银行账户
        Object bankAccount = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("银行账户").getName());
        LOGGER.info("银行账户: " + bankAccount);
        // 3. 账户名称
        Object accountName = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("账户名称").getName());
        LOGGER.info("账户名称: " + accountName);
        // 4. 网点名称
        Object branchName = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("网点名称").getName());
        LOGGER.info("网点名称: " + branchName);
        // 5. 开户银行
        Object openingBank = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("开户银行").getName());
        LOGGER.info("开户银行: " + openingBank);
        // 6. 联行号
        Object bankCode = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("联行号").getName());
        LOGGER.info("联行号: " + bankCode);
        // 7. 币别
        Object currency = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("币别").getName());
        LOGGER.info("币别: " + currency);
        // 8. 默认
        Object isDefault = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("默认").getName());
        LOGGER.info("默认: " + isDefault);
        // 9. SwiftCode
        Object swiftCode = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("SwiftCode").getName());
        LOGGER.info("SwiftCode: " + swiftCode);

        Map<String, Object> bankInfoItem = new HashMap<>();
        bankInfoItem.put("FBankCode", bankAccount);
        bankInfoItem.put("FBankHolder", accountName);
        bankInfoItem.put("FBankDetail", Collections.singletonMap("FNUMBER", branchName));
        bankInfoItem.put("FOpenBankName", openingBank);
        bankInfoItem.put("FCNAPS", bankCode);
        bankInfoItem.put("FBankCurrencyId", Collections.singletonMap("FNumber", currency));
        bankInfoItem.put("FBankIsDefault", isDefault);

        LOGGER.info("银行信息构建完成");
        return bankInfoItem;
    }


}
