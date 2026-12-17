package com.grandy.framework.util;

import com.alibaba.fastjson2.JSON;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Engineering-grade HTTP Utils based on OkHttp3
 * <p>
 * Features:
 * - Reusable OkHttpClient
 * - Clear exception semantics
 * - Preserve error response body
 * - Avoid null return values
 * - Extensible client configuration
 */
public class HttpUtils {

    private static final Logger log = LoggerFactory.getLogger(HttpUtils.class);

    private static final OkHttpClient DEFAULT_CLIENT = defaultClient();

    public static final MediaType JSON_TYPE =
            MediaType.get("application/json; charset=utf-8");

    /* =========================
       Public GET APIs
       ========================= */

    public static String get(String url) {
        return get(url, null, DEFAULT_CLIENT);
    }

    public static String get(String url, Map<String, String> headers) {
        return get(url, headers, DEFAULT_CLIENT);
    }

    public static String get(String url, Map<String, String> headers, Map<String, String> queryParams) {
        HttpUrl.Builder urlBuilder = Objects.requireNonNull(HttpUrl.parse(url)).newBuilder();
        if (queryParams != null && !queryParams.isEmpty()) {
            queryParams.forEach(urlBuilder::addQueryParameter);
        }
        String fullUrl = urlBuilder.build().toString();
        return get(fullUrl, headers);
    }

    public static String get(String url,
                             Map<String, String> headers,
                             OkHttpClient client) {

        Request.Builder builder = new Request.Builder().url(url).get();
        addHeaders(builder, headers);
        return execute(builder.build(), client);
    }

    /* =========================
       Public POST APIs
       ========================= */

    public static String postJson(String url, Object body) {
        return postJson(url, body, null, DEFAULT_CLIENT);
    }

    public static String postJson(String url,
                                  Object body,
                                  Map<String, String> headers) {
        return postJson(url, body, headers, DEFAULT_CLIENT);
    }

    public static String postJson(String url,
                                  Object body,
                                  Map<String, String> headers,
                                  OkHttpClient client) {

        String json = JSON.toJSONString(body);
        RequestBody requestBody = RequestBody.create(json, JSON_TYPE);

        Request.Builder builder = new Request.Builder()
                .url(url)
                .post(requestBody);

        addHeaders(builder, headers);
        return execute(builder.build(), client);
    }

    public static String postForm(String url, Map<String, String> formData) {
        return postForm(url, formData, null, DEFAULT_CLIENT);
    }

    public static String postForm(String url, Map<String, String> formData, Map<String, String> headers) {
        return postForm(url, formData, headers, DEFAULT_CLIENT);
    }

    public static String postForm(String url, Map<String, String> formData, Map<String, String> headers, OkHttpClient client) {
        FormBody.Builder formBuilder = new FormBody.Builder();
        if (formData != null && !formData.isEmpty()) {
            formData.forEach(formBuilder::add);
        }
        RequestBody requestBody = formBuilder.build();

        Request.Builder builder = new Request.Builder()
                .url(url)
                .post(requestBody);

        addHeaders(builder, headers);
        return execute(builder.build(), client);
    }

    public static String postMultipart(String url, Map<String, String> formData, Map<String, byte[]> fileData) {
        return postMultipart(url, formData, fileData, null, DEFAULT_CLIENT);
    }

    public static String postMultipart(String url, Map<String, String> formData, Map<String, byte[]> fileData, Map<String, String> headers) {
        return postMultipart(url, formData, fileData, headers, DEFAULT_CLIENT);
    }

    public static String postMultipart(String url, Map<String, String> formData, Map<String, byte[]> fileData, Map<String, String> headers, OkHttpClient client) {
        MultipartBody.Builder multipartBuilder = new MultipartBody.Builder().setType(MultipartBody.FORM);

        if (formData != null && !formData.isEmpty()) {
            formData.forEach(multipartBuilder::addFormDataPart);
        }

        if (fileData != null && !fileData.isEmpty()) {
            fileData.forEach((name, bytes) -> {
                RequestBody fileBody = RequestBody.create(bytes, MediaType.parse("application/octet-stream"));
                multipartBuilder.addFormDataPart(name, name, fileBody);
            });
        }

        RequestBody requestBody = multipartBuilder.build();

        Request.Builder builder = new Request.Builder()
                .url(url)
                .post(requestBody);

        addHeaders(builder, headers);
        return execute(builder.build(), client);
    }

    /* =========================
       Core execute logic
       ========================= */

    private static String execute(Request request, OkHttpClient client) {
        try (Response response = client.newCall(request).execute()) {

            ResponseBody responseBody = response.body();
            String body = responseBody != null ? responseBody.string() : "";

            if (!response.isSuccessful()) {
                log.error(
                        "HTTP request failed, code: {}, url: {}, body: {}",
                        response.code(),
                        request.url(),
                        body
                );
                throw new HttpRequestException(
                        response.code(),
                        request.url().toString(),
                        body
                );
            }

            return body;

        } catch (IOException e) {
            log.error(
                    "HTTP request IO error, url: {}, message: {}",
                    request.url(),
                    e.getMessage(),
                    e
            );
            throw new HttpRequestException(
                    -1,
                    request.url().toString(),
                    e.getMessage(),
                    e
            );
        }
    }

    /* =========================
       Helper methods
       ========================= */

    private static void addHeaders(Request.Builder builder,
                                   Map<String, String> headers) {
        if (headers != null && !headers.isEmpty()) {
            headers.forEach(builder::addHeader);
        }
    }

    private static OkHttpClient defaultClient() {
        return new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
    }

    /* =========================
       Custom Exception
       ========================= */

    public static class HttpRequestException extends RuntimeException {

        private final int statusCode;
        private final String url;
        private final String responseBody;

        public HttpRequestException(int statusCode,
                                    String url,
                                    String responseBody) {
            super("HTTP request failed, code=" + statusCode + ", url=" + url);
            this.statusCode = statusCode;
            this.url = url;
            this.responseBody = responseBody;
        }

        public HttpRequestException(int statusCode,
                                    String url,
                                    String responseBody,
                                    Throwable cause) {
            super("HTTP request failed, code=" + statusCode + ", url=" + url, cause);
            this.statusCode = statusCode;
            this.url = url;
            this.responseBody = responseBody;
        }

        public int getStatusCode() {
            return statusCode;
        }

        public String getUrl() {
            return url;
        }

        public String getResponseBody() {
            return responseBody;
        }
    }
}
