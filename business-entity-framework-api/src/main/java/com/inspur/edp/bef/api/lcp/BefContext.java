/*
 *    Copyright © OpenAtom Foundation.
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package com.inspur.edp.bef.api.lcp;

import com.inspur.edp.bef.api.context.IBefBizContext;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.core.context.BizContext;
import org.springframework.lang.NonNull;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * bef的上下文，使用方应注意，通过不同方法设置的上下文变量，有些仅限当前请求内使用，有些可以跨请求使用
 */
public class BefContext {

    /**
     * 是否启用最后修改人字段的修改
     */
    private static final String Key_EnableLastModifiedBy = "timeStampLastModifiedBy";
    private static final String Key_IsBeforeSaving = "isBeforeSaving";
    private final IBefBizContext befBizContext;
    private AuthInfo authInfo;
    /**
     * 上下文变量集合（不跨请求）
     * 为兼容原有的程序，如果value值为基本数据类型，同步至sessionItems中
     */
    private BizMap<String, Object> parameters;
    /**
     * 获取当前Session的SessionId
     */
    private String privateCurrentSessionId;
    private String privateCurrentOperationType;

    private BefContext(IBefBizContext befBizContext) {
        this.befBizContext = befBizContext;
    }

    /**
     * 获取当前BefContext。
     * 当上下文不存在Bef会话时，返回null
     *
     * @return
     */
    public static BefContext getCurrent() {
        //获取当前BizContext
        BizContext bizContext = CAFContext.current.getBizContext();
        //如果bizContext为null 或 bizContext非Bef上下文，返回null
        if (bizContext == null || !(bizContext instanceof IBefBizContext)) {
            // todo 什么场景会不是此类型？是否正常
            return null;
        }
        IBefBizContext befBizContext = (IBefBizContext) bizContext;
        return getBefContext(befBizContext);
    }

    /**
     * 根据BizContext获取当前BefContext。
     *
     * @return
     */
    public static BefContext getBefContext(@NonNull IBefBizContext befBizContext) {
        if (befBizContext.getBefContext() == null) {
            BefContext befContext = new BefContext(befBizContext);
            befBizContext.setBefContext(befContext);
        }
        return befBizContext.getBefContext();
    }

    public IBefBizContext getBefBizContext() {
        return befBizContext;
    }

    /**
     * 是否包含指定key的变量
     *
     * @param key
     * @return
     */
    public Boolean containsSessionItem(@NonNull String key) {
        return this.befBizContext.containsSessionItem(key);
    }

    /**
     * 返回跨请求的上下文变量
     *
     * @param key
     * @return 如果指定的key不存在，返回null
     */
    public String getSessionItem(@NonNull String key) {
        //本身不进行存储，从BefBizContext中获取
        return this.befBizContext.getSessionItem(key);
    }

    /**
     * 设置跨请求的上下文变量
     *
     * @param key
     * @param value
     */
    public void setSessionItem(@NonNull String key, @NonNull String value) {
        //本身不进行存储，委托给BefBizContext
        this.befBizContext.setSessionItem(key, value);
    }

    /**
     * 参数字典，可以包含年度表信息等
     */
    public final HashMap<String, Object> getParams() {
        if (parameters == null) {
            parameters = new BizMap<>((BizContext) this.befBizContext);
        }
        return parameters;
    }

    public final void setVariable(String varName, Object value) {
        getParams().put(varName, value);
//        //兼容，将基本数据类型同时加入sessionItems（如已有，则不添加）
//        if(value!=null && isPrimitive(value) && !containsSessionItem(varName)){
//            this.setSessionItem(varName,value + "");
//        }
    }

    public final boolean containsVariable(String varName) {
        return getParams().containsKey(varName);
    }

    public final Object getVariable(String varName) {
        return getParams().get(varName);
//        if(containsVariable(varName)) {
//            return getParams().get(varName);
//        }
//        //兼容
//        return this.getSessionItem(varName);
    }


    public boolean isEnableTimeStampLastModifiedBy() {
        return getParams().containsKey(Key_EnableLastModifiedBy);
    }

    public void setEnableTimeStampLastModifiedBy(boolean value) {
        if (value)
            getParams().put(Key_EnableLastModifiedBy, "t");
        else
            getParams().remove(Key_EnableLastModifiedBy);
    }

    /**
     * bef的状态
     */
    @Deprecated
    public final BefStatus getBefStatus() {
        BefStatus befStatus = new BefStatus();
        befStatus.setIsBeforeSaving(getIsBeforeSaving());
        return befStatus;
    }

    public final boolean getIsBeforeSaving() {
        return getParams().containsKey(Key_IsBeforeSaving);
    }

    public final void setIsBeforeSaving(boolean value) {
        if (value)
            getParams().put(Key_IsBeforeSaving, "t");
        else
            getParams().remove(Key_IsBeforeSaving);
    }

    public final String getCurrentSessionId() {
        return privateCurrentSessionId;
    }

    public final void setCurrentSessionId(String value) {
        privateCurrentSessionId = value;
    }

    /**
     * 权限信息类
     */
    public final AuthInfo getAuthInfo() {
        if (authInfo == null) {
            authInfo = new AuthInfo();
        }
        return authInfo;
    }

    public final String getCurrentOperationType() {
        return privateCurrentOperationType;
    }

    public final void setCurrentOperationType(String value) {
        privateCurrentOperationType = value;
    }

    /**
     * 判断数据是否为基本类型
     *
     * @param obj
     * @return
     */
    private boolean isPrimitive(Object obj) {
        return obj instanceof Integer
                || obj instanceof Double
                || obj instanceof Float
                || obj instanceof Long
                || obj instanceof Boolean
                || obj instanceof Byte
                || obj instanceof Short
                || obj instanceof Character
                || obj instanceof String;
    }

    class BizMap<String, Object> extends HashMap {
        private BizContext bizContext;

        public BizMap(BizContext bizContext) {
            this.bizContext = bizContext;
        }

        @Override
        public java.lang.Object put(java.lang.Object key, java.lang.Object value) {
            bizContext.put(key.toString(), value);
            return null;
        }

        @Override
        public int size() {
            return bizContext.getItems().size();
        }

        @Override
        public boolean isEmpty() {
            return bizContext.getItems().isEmpty();
        }

        @Override
        public java.lang.Object get(java.lang.Object key) {
            return bizContext.getItems().get(key);
        }

        @Override
        public boolean containsKey(java.lang.Object key) {
            return bizContext.getItems().containsKey(key);
        }

        @Override
        public void putAll(Map m) {
            bizContext.getItems().putAll(m);
        }

        @Override
        public java.lang.Object remove(java.lang.Object key) {
            return bizContext.getItems().remove(key);
        }

        @Override
        public java.lang.Object getOrDefault(java.lang.Object key, java.lang.Object defaultValue) {
            return bizContext.getItems().getOrDefault(key, defaultValue);
        }

        @Override
        public java.lang.Object putIfAbsent(java.lang.Object key, java.lang.Object value) {
            return bizContext.getItems().putIfAbsent(key, value);
        }

        @Override
        public boolean remove(java.lang.Object key, java.lang.Object value) {
            return bizContext.getItems().remove(key, value);
        }

        @Override
        public boolean replace(java.lang.Object key, java.lang.Object oldValue, java.lang.Object newValue) {
            return bizContext.getItems().replace(key, oldValue, newValue);
        }

        @Override
        public java.lang.Object replace(java.lang.Object key, java.lang.Object value) {
            return bizContext.getItems().replace(key, value);
        }

        @Override
        public java.lang.Object computeIfAbsent(java.lang.Object key, Function mappingFunction) {
            return bizContext.getItems().computeIfAbsent(key, mappingFunction);
        }

        @Override
        public java.lang.Object computeIfPresent(java.lang.Object key, BiFunction remappingFunction) {
            return bizContext.getItems().computeIfPresent(key, remappingFunction);
        }

        @Override
        public java.lang.Object compute(java.lang.Object key, BiFunction remappingFunction) {
            return bizContext.getItems().compute(key, remappingFunction);
        }

        @Override
        public java.lang.Object merge(java.lang.Object key, java.lang.Object value, BiFunction remappingFunction) {
            return bizContext.getItems().merge(key, value, remappingFunction);
        }

        @Override
        public void forEach(BiConsumer action) {
            bizContext.getItems().forEach(action);
        }

        @Override
        public void replaceAll(BiFunction function) {
            bizContext.getItems().replaceAll(function);
        }

        @Override
        public void clear() {
            bizContext.getItems().clear();
        }

        @Override
        public boolean containsValue(java.lang.Object value) {
            return bizContext.getItems().containsValue(value);
        }

        @Override
        public Set keySet() {
            return bizContext.getItems().keySet();
        }

        @Override
        public Collection values() {
            return bizContext.getItems().values();
        }

        @Override
        public Set<Entry> entrySet() {
            return bizContext.getItems().entrySet();
        }
    }
}
