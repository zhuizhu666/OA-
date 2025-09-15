package com.seeyon.apps.kkBatchQueryButton.button;

import com.seeyon.cap4.form.bean.FormBean;
//import com.seeyon.cap4.form.bean.FormSaveAsBean;
//import com.seeyon.cap4.form.bean.button.BtnParamDefinition;
import com.seeyon.cap4.form.bean.button.CommonBtn;
//import com.seeyon.cap4.form.modules.importandexport.BusinessDataBean;
import com.seeyon.cap4.form.util.Enums;
//import com.seeyon.ctp.common.i18n.ResourceUtil;
import com.seeyon.ctp.util.json.JSONUtil;
import www.seeyon.com.utils.UUIDUtil;

//import java.util.Arrays;
import java.util.HashMap;
//import java.util.List;
import java.util.Map;

public class KKBatchQueryBtn extends CommonBtn {
    public KKBatchQueryBtn() {
    }

    public void init() {
        this.setPluginId("kkBatchQueryButton");
        this.setIcon("cap-icon-custom-button");
    }

    public boolean canUse(Enums.FormType formType) {
        return true;
    }

    public String getKey() {
        return "5299202173270296436";
    }

    public String getNameSpace() {
        return "customBtn_" + this.getKey();
    }

    public String getText() {
        return "批量查询更新";
    }

    public String getPCInjectionInfo() {
        Map<String, Object> pMap = new HashMap();
        pMap.put("path", "apps_res/cap/customCtrlResources/kkBatchQueryButton/");
        pMap.put("jsUri", "js/index.js");
        pMap.put("initMethod", "init");
        pMap.put("nameSpace", this.getNameSpace());
        return JSONUtil.toJSONString(pMap);
    }

    public String getMBInjectionInfo() {
        return null;
    }

    public static void main(String[] args) {
        System.out.println(UUIDUtil.getAbsUUIDLong());
    }

    /**
     * 批量查询更新企业信息
     * @param rowIds 用户勾选的记录 ID 列表
     * @param formId 表单 ID
     */
    public void batchQueryUpdate(String[] rowIds, String formId) {
    }
}
