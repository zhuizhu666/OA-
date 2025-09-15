package com.seeyon.apps.kkSupplier.utils.http;

import com.alibaba.fastjson.JSONObject;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.apache.http.Header;
import org.apache.http.HttpEntity;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpEntityEnclosingRequestBase;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpRequestBase;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.util.EntityUtils;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.util.Map;
import java.util.Set;

/**
 * @author ning0
 * @date 2025/7/25 上午10:29
 * @description HttpRestUtil
 **/
public class HttpRestUtil {
    private static final Log LOGGER = LogFactory.getLog(HttpRestUtil.class);
    // 编码格式。发送编码格式统一用UTF-8
    private static final String ENCODING = "UTF-8";
    private static final String EMPTY_STR = "";
    private static PoolingHttpClientConnectionManager cm;

    private static void init() {
        if (cm == null) {
            cm = new PoolingHttpClientConnectionManager();
            cm.setMaxTotal(50);// 整个连接池最大连接数
            cm.setDefaultMaxPerRoute(5);// 每路由最大连接数，默认值是2
        }
    }

    /**
     * 封装请求头
     *
     * @param params
     * @param httpMethod
     */
    private static void packageHeader(Map<String, Object> params, HttpRequestBase httpMethod) {
        if (params != null) {
            Set<Map.Entry<String, Object>> entrySet = params.entrySet();
            for (Map.Entry<String, Object> entry : entrySet) {
                // 设置到请求头到HttpRequestBase对象中
                httpMethod.setHeader(entry.getKey(), entry.getValue().toString());
            }
        }
    }

    /**
     * 封装 post 请求参数
     * application/json
     *
     * @param params
     * @param httpMethod
     * @throws UnsupportedEncodingException
     */
    private static void packagePostParams(Map<String, Object> params, HttpEntityEnclosingRequestBase httpMethod) throws UnsupportedEncodingException {
        if (params != null) {
            String paramsStr = JSONObject.toJSONString(params);
            StringEntity entity = new StringEntity(paramsStr, "UTF-8");
            entity.setContentType("application/json");
            httpMethod.setEntity(entity);
        }
    }

    /**
     * 通过连接池获取HttpClient
     */
    private static CloseableHttpClient getHttpClient() {
        init();
        return HttpClients.custom().setConnectionManager(cm).build();
    }

    /**
     * 处理Http请求
     * 返回响应结果
     *
     * @param request
     * @return
     * @throws IOException
     */
    private static String getResult(HttpRequestBase request) throws IOException {
        RequestConfig requestConfig = RequestConfig.custom().setConnectTimeout(60000)
                .setConnectionRequestTimeout(60000).setSocketTimeout(60000).build();
        request.setConfig(requestConfig);//
        CloseableHttpClient httpClient = getHttpClient();
        CloseableHttpResponse response = httpClient.execute(request);
        HttpEntity entity = response.getEntity();
        if (entity != null) {
            String result = EntityUtils.toString(entity, ENCODING);
            response.close();
            return result;
        }
        return EMPTY_STR;
    }

    /**
     * post 请求 json
     *
     * @param URL
     * @param headers
     * @param params
     * @return
     * @throws IOException
     */
    public static String doPost(String URL, Map<String, Object> headers, Map<String, Object> params) throws IOException {
        HttpPost httpPost = new HttpPost(URL);
        packageHeader(headers, httpPost);
        packagePostParams(params, httpPost);
        return getResult(httpPost);
    }

    /**
     * post 请求 json，返回Set-Cookie
     *
     * @param URL
     * @param headers
     * @param params
     * @return Set-Cookie字符串，若无则返回null
     * @throws IOException
     */
    public static String doPostGetCookie(String URL, Map<String, Object> headers, Map<String, Object> params) throws IOException {
        HttpPost httpPost = new HttpPost(URL);
        packageHeader(headers, httpPost);
        packagePostParams(params, httpPost);

        RequestConfig requestConfig = RequestConfig.custom().setConnectTimeout(60000)
                .setConnectionRequestTimeout(60000).setSocketTimeout(60000).build();
        httpPost.setConfig(requestConfig);
        CloseableHttpClient httpClient = getHttpClient();
        CloseableHttpResponse response = httpClient.execute(httpPost);
        try {
            Header[] cookies = response.getHeaders("Set-Cookie");
            if (cookies != null && cookies.length > 0) {
                StringBuilder sb = new StringBuilder();
                for (Header cookie : cookies) {
                    String value = cookie.getValue();
                    String keyValue = value.split(";", 2)[0]; // 只取 key=value
                    if (sb.length() > 0) sb.append("; ");
                    sb.append(keyValue);
                }
                return sb.toString();
            }
        } finally {
            response.close();
        }
        return null;
    }

}
