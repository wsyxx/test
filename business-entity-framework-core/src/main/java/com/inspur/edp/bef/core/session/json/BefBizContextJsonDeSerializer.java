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

package com.inspur.edp.bef.core.session.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.inspur.edp.bef.core.exception.ExceptionCode;
import com.inspur.edp.bef.core.session.BefBizContext;
import com.inspur.edp.bef.entity.exception.BefRunTimeBaseException;
import com.inspur.edp.cef.designtime.api.json.SerializerUtils;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.time.ZonedDateTime;

@Slf4j
public class BefBizContextJsonDeSerializer extends JsonDeserializer<BefBizContext> {
    static ObjectMapper mapper = new ObjectMapper();
    static JavaTimeModule module = new JavaTimeModule();

    static {
        mapper.registerModule(module);
    }

    @Override
    public BefBizContext deserialize(JsonParser jsonParser, DeserializationContext deserializationContext) throws IOException, JsonProcessingException {
        BefBizContext befBizContext = new BefBizContext();
        SerializerUtils.readStartObject(jsonParser);


        while (jsonParser.getCurrentToken() == JsonToken.FIELD_NAME) {
            String propName = SerializerUtils.readPropertyName(jsonParser);
            this.readPropertyValue(befBizContext, propName, jsonParser);
        }

        SerializerUtils.readEndObject(jsonParser);
        return befBizContext;
    }

    private void readPropertyValue(BefBizContext befBizContext, String propName, JsonParser jsonParser) throws IOException {
        switch (propName) {
            case BefBizContextConst.ID:
                befBizContext.setId(SerializerUtils.readPropertyValue_String(jsonParser));
                break;
            case BefBizContextConst.CreationDate: {
                try {
                    ZonedDateTime time = mapper.readValue(jsonParser, ZonedDateTime.class);
                    befBizContext.setCreationDate(time);
                    jsonParser.nextToken();
                    break;
                } catch (IOException e) {
                    throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5073, e);
                }
            }
            case BefBizContextConst.Items:
                befBizContext.getItems().putAll(MapSerialzerUtil.readMap(jsonParser, befBizContext.getItems().getClass().getName()));
                jsonParser.nextToken();
                break;
            case BefBizContextConst.ParentId:
                befBizContext.setParentId(SerializerUtils.readPropertyValue_String(jsonParser));
                break;
            case BefBizContextConst.SessionID:
                befBizContext.setSessionId(SerializerUtils.readPropertyValue_String(jsonParser));
                break;
            default:
                throw new BefRunTimeBaseException(ExceptionCode.BEF_RUNTIME_5033, propName);
        }
    }
}
