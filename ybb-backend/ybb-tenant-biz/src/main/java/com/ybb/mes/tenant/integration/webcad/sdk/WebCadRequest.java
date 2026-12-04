package com.ybb.mes.tenant.integration.webcad.sdk;

import lombok.Data;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebCAD SDK 统一请求基类（对标金蝶 BaseRequest）。
 *
 * <p>采用泛型绑定，自动推导对应的响应实体 Class，保证类型安全与自动反序列化。
 *
 * @param <T> 绑定的响应类型
 */
@Data
public abstract class WebCadRequest<T extends WebCadResponse<?>> {

    /** 接口标识 / 中文名称 */
    private String apiName;

    /** HTTP 方法：GET / POST */
    private String httpMethod = "GET";

    /** 相对路径（必须引用 WebCadApiPaths） */
    private String requestPath;

    /** 网关地址覆盖（为空则使用配置的网关；如 getTaskStatus 固定走 gstarcadsdk） */
    private String gatewayUrl;

    /** 查询参数（URL Query） */
    private Object queryParams;

    /** POST 请求体 */
    private Object requestBody;

    private static final Map<String, Class<?>> RESPONSE_CLASS_CACHE = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public Class<T> getResponseClass() {
        String className = this.getClass().getName();
        if (RESPONSE_CLASS_CACHE.containsKey(className)) {
            return (Class<T>) RESPONSE_CLASS_CACHE.get(className);
        }
        Type genericSuperclass = this.getClass().getGenericSuperclass();
        if (genericSuperclass instanceof ParameterizedType pt) {
            Type[] args = pt.getActualTypeArguments();
            if (args != null && args.length > 0) {
                Type type = args[0];
                if (type instanceof Class<?> clazz) {
                    RESPONSE_CLASS_CACHE.put(className, clazz);
                    return (Class<T>) clazz;
                }
                if (type instanceof ParameterizedType inner && inner.getRawType() instanceof Class<?> raw) {
                    RESPONSE_CLASS_CACHE.put(className, raw);
                    return (Class<T>) raw;
                }
            }
        }
        throw new IllegalStateException("请求类 " + className + " 未明确指定泛型响应实体");
    }
}
