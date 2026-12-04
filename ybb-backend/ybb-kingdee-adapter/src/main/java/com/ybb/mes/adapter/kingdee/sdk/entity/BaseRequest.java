package com.ybb.mes.adapter.kingdee.sdk.entity;

import lombok.Data;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 金蝶云 SDK 统一请求基类
 * 采用泛型绑定，自动推导对应的响应实体 Class，保证类型安全与自动反序列化
 *
 * @param <T> 绑定的响应类型
 */
@Data
public abstract class BaseRequest<T extends BaseResponse<?>> {

    /**
     * 接口标识 / 中文名称
     */
    private String apiName;

    /**
     * HTTP 方法: GET, POST
     */
    private String httpMethod = "GET";

    /**
     * 相对路径 (由具体子类指定，必须引用 ApiConstants)
     */
    private String requestPath;

    /**
     * 查询参数 (URL Query)，直接传强类型 Params 实体，字段名由 @JSONField 声明
     */
    private Object queryParams;

    /**
     * 请求体数据 (POST Body)
     */
    private Object requestBody;

    private static final Map<String, Class<?>> RESPONSE_CLASS_CACHE = new ConcurrentHashMap<>();

    /**
     * 运行时反射提取泛型绑定响应实体类
     */
    @SuppressWarnings("unchecked")
    public Class<T> getResponseClass() {
        String className = this.getClass().getName();
        if (RESPONSE_CLASS_CACHE.containsKey(className)) {
            return (Class<T>) RESPONSE_CLASS_CACHE.get(className);
        }

        Type genericSuperclass = this.getClass().getGenericSuperclass();
        if (genericSuperclass instanceof ParameterizedType pt) {
            Type[] actualTypeArguments = pt.getActualTypeArguments();
            if (actualTypeArguments != null && actualTypeArguments.length > 0) {
                Type type = actualTypeArguments[0];
                if (type instanceof Class<?> clazz) {
                    RESPONSE_CLASS_CACHE.put(className, clazz);
                    return (Class<T>) clazz;
                } else if (type instanceof ParameterizedType innerPt) {
                    Type rawType = innerPt.getRawType();
                    if (rawType instanceof Class<?> rawClazz) {
                        RESPONSE_CLASS_CACHE.put(className, rawClazz);
                        return (Class<T>) rawClazz;
                    }
                }
            }
        }
        throw new IllegalStateException("请求类 " + className + " 未明确指定泛型响应实体");
    }
}
