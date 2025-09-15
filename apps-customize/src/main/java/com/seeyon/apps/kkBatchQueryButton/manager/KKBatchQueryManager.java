package com.seeyon.apps.kkBatchQueryButton.manager;

import com.seeyon.cap4.form.bean.FormDataMasterBean;
import com.seeyon.ctp.util.annotation.AjaxAccess;

import java.util.List;
import java.util.Map;

public interface KKBatchQueryManager {

    @AjaxAccess
    List<FormDataMasterBean> batchQueryUpdate(Map<String, Object> formIdList);
}