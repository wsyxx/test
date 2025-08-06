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

package com.inspur.edp.cef.spi.jsonser.abstractcefchange;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.inspur.edp.cef.api.manager.serialize.CefSerializeContext;
import com.inspur.edp.cef.entity.entity.IMultiLanguageData;
import com.inspur.edp.cef.entity.i18n.MultiLanguageInfo;
import com.inspur.edp.cef.spi.entity.info.propertyinfo.DataTypePropertyInfo;
import com.inspur.edp.cef.spi.entity.info.propertyinfo.ObjectType;
import com.inspur.edp.cef.spi.jsonser.base.StringUtils;
import lombok.SneakyThrows;

import java.io.IOException;
import java.util.Map;
import java.util.Map.Entry;

public class MultiLangSerializationUtil {

    private MultiLangSerializationUtil() {
    }

    public static void serialize(JsonGenerator jsonGenerator,
                                 IMultiLanguageData multiLanguageData) throws IOException {
        Map<String, MultiLanguageInfo> infos = multiLanguageData.getMultiLanguageInfos();
        if (infos == null) {
            return;
        }
        for (Entry<String, MultiLanguageInfo> entrySet : infos.entrySet()) {
            String propName = entrySet.getKey().split(MultiLanguageInfo.MULTILANGUAGETOKEN)[0];
            // 此处2步处理，为了只对属性名toCamel，不影响后缀
            jsonGenerator.writeFieldName(
                    StringUtils.toCamelCase(propName).concat(MultiLanguageInfo.MULTILANGUAGETOKEN));
            if (entrySet.getValue() == null) {
                jsonGenerator.writeObject(null);
                continue;
            }
            jsonGenerator.writeObject(entrySet.getValue().getPropValueMap());
        }
    }

    /**
     * 循环写国际化json数据，结构类似：
     * \"Name_MULTILANGUAGE\":{\"zh-CHS\":\"李孟\",\"en\":\"limengtr\"},
     * \"Code_MULTILANGUAGE\":{\"zh-CHS\":\"中国银行\",\"en\":\"ChinaBank\"},
     * \"BillCode_MULTILANGUAGE\":{\"zh-CHS\":{\"billCode\":\"业务编号\"},\"en\":{\"billCode\":\"BillCode\"}},
     * \"BillIntroduction_MULTILANGUAGE\":{\"zh-CHS\":{\"udtText\":\"业务说明\"},\"en\":{\"udtText\":\"BillIntroduction\"}}}"}
     * @param jsonGenerator
     * @param multiLanguageInfo
     * @param dataTypePropertyInfo
     * @param serializerProvider
     * @param serContext
     * @throws IOException
     */
    @SneakyThrows
    public static void serialize(JsonGenerator jsonGenerator, MultiLanguageInfo multiLanguageInfo,
                                 DataTypePropertyInfo dataTypePropertyInfo, SerializerProvider serializerProvider,
                                 CefSerializeContext serContext) throws IOException {
        // 此处2步处理，为了只对属性名toCamel，不影响后缀
        if(!io.iec.edp.caf.commons.utils.StringUtils.isEmpty(dataTypePropertyInfo.getPropertyName())){
            jsonGenerator.writeFieldName(StringUtils.toCamelCase(dataTypePropertyInfo.getPropertyName()).concat(MultiLanguageInfo.MULTILANGUAGETOKEN));
        }else {
            jsonGenerator.writeFieldName(multiLanguageInfo.getPropName());
        }
        jsonGenerator.writeStartObject();
        //循环写每一种语言的对象
        for (Map.Entry<String, Object> entry : multiLanguageInfo.getPropValueMap().entrySet()) {
            //key为language
            dataTypePropertyInfo.write(jsonGenerator,entry.getKey(), entry.getValue(), serializerProvider, serContext);
        }
        jsonGenerator.writeEndObject();
    }
}
