package com.seeyon.apps.kkProductData.event;

import com.seeyon.apps.collaboration.manager.ColManager;
import com.seeyon.apps.collaboration.po.ColSummary;
import com.seeyon.apps.kkProductData.api.WdtClient;
import com.seeyon.cap4.form.api.FormApi4Cap4;
import com.seeyon.cap4.form.bean.FormBean;
import com.seeyon.cap4.form.bean.FormDataMasterBean;
import com.seeyon.cap4.form.bean.FormDataSubBean;
import com.seeyon.cap4.form.bean.FormTableBean;
import com.seeyon.ctp.common.AppContext;
import com.seeyon.ctp.common.constants.ApplicationCategoryEnum;
import com.seeyon.ctp.common.exceptions.BusinessException;
import com.seeyon.ctp.common.formula.manager.FormulaManager;
import com.seeyon.ctp.common.log.CtpLogFactory;
import com.seeyon.ctp.log.common.JsonUtils;

import com.seeyon.ctp.workflow.event.AbstractWorkflowEvent;
import com.seeyon.ctp.workflow.event.WorkflowEventData;
import com.seeyon.ctp.workflow.event.WorkflowEventResult;

import org.apache.commons.logging.Log;


import java.io.*;
import java.sql.SQLException;
import java.util.*;


public class KKProcessEndEvent extends AbstractWorkflowEvent {
    private final Log LOGGER = CtpLogFactory.getLog(KKProcessEndEvent.class);

    private FormulaManager formulaManager = (FormulaManager) AppContext.getBean("formulaManager");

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
        return "处理前推送产品信息数据";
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
     * 在工作项完成前触发，用于推送产品信息数据到外部系统
     */
    @Override
    public WorkflowEventResult onBeforeFinishWorkitem(WorkflowEventData data1) {
        String baseUrl = formulaManager.getFormulaByName("baseUrl").getFormulaExpression();

        LOGGER.info("onBeforeFinishWorkitem处理前事件开始执行");
        Map responseMap = null;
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


            Map<String, Object>[] goods_list = buildRequestParams(formBean, formDataMasterBean);

            LOGGER.info("构建请求参数完成");

            // 调用API推送数据
            String responseString = GoodsPush(baseUrl, goods_list);
            responseMap = JsonUtils.parseObject(responseString, Map.class);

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
        return (WorkflowEventResult) responseMap;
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
    private Map<String, Object>[] buildRequestParams(FormBean formBean, FormDataMasterBean formDataMasterBean) throws
            BusinessException {
        Map<String, Object>[] goods_list = new Map[1];
        Map<String, Object>[] spec_list = new Map[1];
        goods_list[0] = new HashMap<String,Object>();
        spec_list[0] = new HashMap<String, Object>();
        // 获取子表信息
        List<FormTableBean> subTableBeanList = formBean.getSubTableBean();
        if (subTableBeanList != null && !subTableBeanList.isEmpty()) {
            FormTableBean subTableBean = subTableBeanList.get(0);
            List<FormDataSubBean> subData = formDataMasterBean.getSubData(subTableBean.getTableName());
            LOGGER.info("获取子表数据数量: " + subData.size());
            for (FormDataSubBean subDatum : subData) {
                LOGGER.info("开始构建请求参数");
                // 货品编号
                Object goods_no = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("货品编号1").getName());
                goods_list[0].put("goods_no", goods_no);
                // 货品类别
                Object goods_type = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("货品类别1").getName());
                goods_list[0].put("goods_type", goods_type);
                // 货品名称
                Object goods_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("货品名称1").getName());
                goods_list[0].put("goods_name", goods_name);
                // 货品简称
                Object short_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("货品简称1").getName());
                goods_list[0].put("short_name", short_name);
                // 货品别名
                Object alias = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("货品别名1").getName());
                goods_list[0].put("alias", alias);
                // 拼音名称
                Object pinyin = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("拼音名称1").getName());
                goods_list[0].put("pinyin", pinyin);
                // 产地
                Object origin = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("产地1").getName());
                goods_list[0].put("origin", origin);
                // 分类
                Object class_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("分类1").getName());
                goods_list[0].put("class_name", class_name);
                // 品牌
                Object brand_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("品牌1").getName());
                goods_list[0].put("brand_name", brand_name);
                // 基本单位
                Object unit_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("基本单位1").getName());
                goods_list[0].put("unit_name", unit_name);
                // 备注
                Object remark = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("备注1").getName());
                goods_list[0].put("remark", remark);
                // 辅助单位名称
                Object aux_unit_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("辅助单位名称1").getName());
                goods_list[0].put("aux_unit_name", aux_unit_name);
                // 标记名称
                Object flag_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("标记名称1").getName());
                goods_list[0].put("flag_name", flag_name);
                // 仓库编码
                Object add_to_warehouse_nos = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("仓库编码1").getName());
                goods_list[0].put("add_to_warehouse_nos", add_to_warehouse_nos);
                // 单品节点
                Object speco_list = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("单品节点1").getName());
                goods_list[0].put("speco_list", speco_list);

                // 构建明细表实体信息
                // 1. 商家编码
                Object spec_no = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("商家编码").getName());
                spec_list[0].put("spec_no", spec_no);
                // 2. 规格码
                Object spec_code = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("规格码").getName());
                spec_list[0].put("spec_code", spec_code);
                // 3. 主条码
                Object barcode = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("主条码").getName());
                spec_list[0].put("barcode", barcode);
                // 4. 规格名称
                Object spec_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("规格名称").getName());
                spec_list[0].put("spec_name", spec_name);
                // 5. 允许负库存
                Object is_allow_neg_stock = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("允许负库存").getName());
                spec_list[0].put("is_allow_neg_stock", is_allow_neg_stock);
                // 6. 是否启用序列号
                Object is_sn_enable = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否启用序列号").getName());
                spec_list[0].put("is_sn_enable", is_sn_enable);
                // 7. 是否启用同一批次出库
                Object is_single_batch = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否启用同一批次出库").getName());
                spec_list[0].put("is_single_batch", is_single_batch);
                // 8. 是否出库不用验货
                Object is_not_need_examine = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否出库不用验货").getName());
                spec_list[0].put("is_not_need_examine", is_not_need_examine);
                // 9. 是否允许0成本
                Object is_zero_cost = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否允许0成本").getName());
                spec_list[0].put("is_zero_cost", is_zero_cost);
                // 10. 是否允许低于成本价
                Object is_lower_cost = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否允许低于成本价").getName());
                spec_list[0].put("is_lower_cost", is_lower_cost);
                // 11. 是否航空禁运
                Object is_not_use_air = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否航空禁运").getName());
                spec_list[0].put("is_not_use_air", is_not_use_air);
                // 12. 是否畅销品
                Object is_popular = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否畅销品").getName());
                spec_list[0].put("is_popular", is_popular);
                // 13. 补货
                Object replenish_type = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("补货").getName());
                spec_list[0].put("replenish_type", replenish_type);
                // 14. 拆分
                Object large_type = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("拆分").getName());
                spec_list[0].put("large_type", large_type);
                // 15. 基本单位
                Object spec_unit_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("基本单位-明细").getName());
                spec_list[0].put("spec_unit_name", spec_unit_name);
                // 16. 最低价
                Object lowest_price = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("最低价").getName());
                spec_list[0].put("lowest_price", lowest_price);
                // 17. 免税/不征税
                Object tax_type = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("免税-不征税").getName());
                spec_list[0].put("tax_type", tax_type);
                // 18. 图片url地址
                Object img_url = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("图片url地址").getName());
                spec_list[0].put("img_url", img_url);
                // 19. 零售价
                Object retail_price = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("零售价").getName());
                spec_list[0].put("retail_price", retail_price);
                // 20. 批发价
                Object wholesale_price = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否同步供销21").getName());
                spec_list[0].put("wholesale_price", wholesale_price);
                // 21. 会员价
                Object member_price = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("会员价").getName());
                spec_list[0].put("member_price", member_price);
                // 22. 市场价
                Object market_price = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("市场价").getName());
                spec_list[0].put("market_price", market_price);
                // 23. 销售积分
                Object sale_score = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("销售积分").getName());
                spec_list[0].put("sale_score", sale_score);
                // 25. 拣货积分
                Object pick_score = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("拣货积分").getName());
                spec_list[0].put("pick_score", pick_score);
                // 26. 有效期天数
                Object validity_days = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("有效期天数").getName());
                spec_list[0].put("validity_days", validity_days);
                // 27. 重量
                Object weight = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("重量").getName());
                spec_list[0].put("weight", weight);
                // 28. 长
                Object length = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("长").getName());
                spec_list[0].put("length", length);
                // 29. 宽
                Object width = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("宽").getName());
                spec_list[0].put("width", width);
                // 30. 高
                Object height = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否同步供销2").getName());
                spec_list[0].put("height", height);
                // 31. 税率
                Object tax_rate = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("税率").getName());
                spec_list[0].put("tax_rate", tax_rate);
                // 32. 单品辅助单位名称
                Object spec_aux_unit_name = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("单品辅助单位名称").getName());
                spec_list[0].put("spec_aux_unit_name", spec_aux_unit_name);
                LOGGER.info("单品辅助单位名称: " + spec_aux_unit_name);
                // 33. 税务编码
                Object tax_code = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否同步供销1").getName());
                spec_list[0].put("tax_code", tax_code);
                LOGGER.info("税务编码: " + tax_code);
                // 34. 备注
                Object spec_remark = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("备注-明细").getName());
                spec_list[0].put("spec_remark", spec_remark);
                LOGGER.info("备注: " + spec_remark);
                // 35. 是否同步供销
                Object is_sync_spec = subDatum.getFieldValue(subTableBean.getFieldBeanByDisplay("是否同步供销").getName());
                spec_list[0].put("is_sync_spec", is_sync_spec);
                LOGGER.info("是否同步供销: " + is_sync_spec);
            }
            LOGGER.info("获取子表数据:" + subData);
        } else {
            LOGGER.info("未找到子表信息");
        }
        // 创建返回结果
        goods_list[0].put("spec_list", spec_list);
        LOGGER.info("请求参数构建完成");
        return goods_list;
    }


/**
 * 调用旺店通API推送商品信息
 *
 * @param baseUrl API基础URL
 * @param goods_list 商品列表
 * @return API响应结果
 * @throws Exception
 */
private String GoodsPush(String baseUrl, Map<String, Object>[] goods_list) throws Exception {
    String sid = formulaManager.getFormulaByName("sid").getFormulaExpression();
    String appkey = formulaManager.getFormulaByName("appkey").getFormulaExpression();
    String appsecret = formulaManager.getFormulaByName("appsecret").getFormulaExpression();

    WdtClient client = new WdtClient(sid, appkey, appsecret, baseUrl);

    // 通过封裝的JsonUtils将goods_list解析成json
    String goods_list_json = JsonUtils.toJSONString(Arrays.asList(goods_list));

    Map<String, String> params = new HashMap<String, String>();
    params.put("goods_list", goods_list_json);

    try {
        String response = client.execute("goods_push.php", params);
        LOGGER.info("旺店通API响应: " + response);
        return response;
    } catch (IOException e) {
        LOGGER.error("调用旺店通API异常", e);
        throw e;
    }
}
}

