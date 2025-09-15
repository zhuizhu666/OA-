package com.seeyon.apps.kkSupplier.utils;

import com.seeyon.apps.kkSupplier.utils.http.HttpRestUtil;
import com.seeyon.ctp.common.AppContext;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * @author ning0
 * @date 2025/7/25 上午10:59
 * @description ApiHelper - 用于与金蝶系统进行API交互的工具类
 **/
public class ApiHelper {
    // 从系统配置中获取金蝶API相关参数
    public static final String URL = AppContext.getSystemProperty("kkSupplier.url");
    static final String ACCTID = AppContext.getSystemProperty("kkSupplier.acctId");
    static final String USERNAME = AppContext.getSystemProperty("kkSupplier.username");
    static final String APPID = AppContext.getSystemProperty("kkSupplier.appId");
    static final String APPSECRET = AppContext.getSystemProperty("kkSupplier.appSecret");
    static final String LCID = AppContext.getSystemProperty("kkSupplier.lcId");

    private static final Log log = LogFactory.getLog(ApiHelper.class);
    
    // 存储API路径映射
    private static final Map<String, String> path = new HashMap<String, String>();
    
    // 存储会话信息
    private static String cookieVal = null;
    private static String KDSVCSessionId = null;

    // 初始化API路径映射
    static {
        path.put("Login", "Kingdee.BOS.WebApi.ServicesStub.AuthService.LoginByAppSecret.common.kdsvc");
        path.put("Save", "Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.Save.common.kdsvc");
        path.put("ExecuteBillQuery", "Kingdee.BOS.WebApi.ServicesStub.DynamicFormService.ExecuteBillQuery.common.kdsvc");
    }

    /**
     * 执行单据查询
     * @param params 查询参数
     * @return 查询结果
     * @throws IOException 网络异常时抛出
     */
    public static String executeBillQuery(Map<String, Object> params) throws IOException {
        return postJson("ExecuteBillQuery", params);
    }

    /**
     * 保存单据
     * @param params 保存参数
     * @return 保存结果
     * @throws IOException 网络异常时抛出
     */
    public static String save(Map<String, Object> params) throws IOException {
        return postJson("Save", params);
    }

    /**
     * 统一POST接口调用，自动登录和重试
     * @param apiPathKey API路径键名
     * @param params 请求参数
     * @return API调用结果
     * @throws IOException 网络异常时抛出
     */
    public static String postJson(String apiPathKey, Map<String, Object> params) throws IOException {
        ensureLogin(); // 确保已登录
        Map<String, Object> headers = getDefaultHeaders();
        headers.put("Cookie", cookieVal);
        if (KDSVCSessionId != null) {
            headers.put("KDSVCSessionId", KDSVCSessionId);
        }
        String url = URL + path.get(apiPathKey);
        String result = HttpRestUtil.doPost(url, headers, params);
        
        // 如果会话过期，重新登录并重试一次
        if (isSessionExpired(result)) {
            loginByAppSecret();
            headers.put("Cookie", cookieVal);
            if (KDSVCSessionId != null) {
                headers.put("KDSVCSessionId", KDSVCSessionId);
            }
            result = HttpRestUtil.doPost(url, headers, params);
        }
        return result;
    }

    /**
     * 保证已登录，如果未登录则执行登录操抛出作
     *      * @throws IOException 网络异常时
     */
    private static void ensureLogin() throws IOException {
        if (cookieVal == null) {
            loginByAppSecret();
        }
    }

    /**
     * 使用AppSecret登录并缓存cookie
     * @return 登录是否成功
     * @throws IOException 网络异常时抛出
     */
    public static boolean loginByAppSecret() throws IOException {
        Map<String, Object> loginParams = new HashMap<>();
        loginParams.put("acctid", ACCTID);
        loginParams.put("username", USERNAME);
        loginParams.put("appId", APPID);
        loginParams.put("appSecret", APPSECRET);
        loginParams.put("lcId", LCID);
        Map<String, Object> headers = getDefaultHeaders();
        
        String cookie = HttpRestUtil.doPostGetCookie(URL + path.get("Login"), headers, loginParams);
        if (cookie != null) {
            cookieVal = cookie;
            // 从cookie中提取KDSVCSessionId
            KDSVCSessionId = cookie.split(";")[0].split("=")[1];
            log.info("登录成功！");
            log.info("#kklogs=====【HTTP请求】 登录成功！");
            return true;
        }
        log.info("#kklogs=====【HTTP请求】 登录失败！");
        log.info("【HTTP请求】loginByAppSecret---------------end");
        return false;
    }

    /**
     * 获取默认请求头
     * @return 默认请求头Map
     */
    private static Map<String, Object> getDefaultHeaders() {
        Map<String, Object> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        log.info("#kklogs=====【HTTP请求】getDefaultHeaders Content-Type 默认请求头=== " + headers);
        return headers;
    }

    /**
     * 判断会话是否失效
     * @param result API调用返回结果
     * @return 会话是否失效
     */
    private static boolean isSessionExpired(String result) {
        // 根据实际返回内容判断会话是否失效
        return result != null && result.contains("会话信息已丢失，请重新登录");
    }

}
