package com.grandy.web.service;

import com.alibaba.fastjson2.JSONObject;
import com.grandy.framework.util.HttpUtils;
import com.grandy.framework.util.RedisUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Slf4j
@Service
public class WxService {
    @Value("${wx.appid}")
    private String appid;

    @Value("${wx.secret}")
    private String secret;

    private final RedisUtil redisUtil;

    public String wxLogin(String jsCode) {
        Map<String, String> queryParams = new HashMap<>();
        queryParams.put("appid", appid);
        queryParams.put("secret", secret);
        queryParams.put("js_code", jsCode);
        queryParams.put("grant_type", "authorization_code");
        String body = HttpUtils.get("https://api.weixin.qq.com/sns/jscode2session", null, queryParams);
        log.info("微信登录结果{}", body);
        JSONObject res = JSONObject.parseObject(body);
        Assert.isTrue(res.getInteger("errcode") == null || res.getInteger("errcode") == 0, res.getString("errmsg"));
        return res.getString("openid");
    }

    public String getPhone(String code) {
        Map<String, Object> params = new HashMap<>();
        params.put("code", code);
        String url = "https://api.weixin.qq.com/wxa/business/getuserphonenumber?access_token=" + getAccessToken();
        String body = HttpUtils.postJson(url, params);
        JSONObject res = JSONObject.parseObject(body);
        log.info("获取手机号结果{}", body);
        Assert.isTrue(res.getInteger("errcode") == null || res.getInteger("errcode") == 0, res.getString("errmsg"));
        return res.getJSONObject("phone_info").getString("purePhoneNumber");
    }

    public String getAccessToken() {
        String token = redisUtil.getCacheObject("wx_access_token");
        if (StringUtils.hasText(token)) {
            return token;
        }
        Map<String, String> queryParams = new HashMap<>();
        queryParams.put("grant_type", "client_credential");
        queryParams.put("appid", appid);
        queryParams.put("secret", secret);
        String body = HttpUtils.get("https://api.weixin.qq.com/cgi-bin/token", null, queryParams);
        JSONObject res = JSONObject.parseObject(body);
        log.info("获取微信access_token结果{}", body);
        Assert.isTrue(res.getInteger("errcode") == null || res.getInteger("errcode") == 0, res.getString("errmsg"));
        String accessToken = res.getString("access_token");
        redisUtil.setCacheObject("wx_access_token", accessToken, 7000L, TimeUnit.SECONDS);
        return accessToken;
    }
}
