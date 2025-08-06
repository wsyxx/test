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

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.inspur.edp.bef.core.session.BefBizContext;
import com.inspur.edp.cef.designtime.api.json.SerializerUtils;
import com.inspur.edp.cef.spi.jsonser.base.StringUtils;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

@Slf4j
public class BefBizContextJsonSerializer extends JsonSerializer<BefBizContext> {
    static ObjectMapper mapper = new ObjectMapper();

    static {
        mapper.registerModule(new JavaTimeModule());
    }

    @Override
    public void serialize(BefBizContext befBizContext, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException {
        SerializerUtils.writeStartObject(jsonGenerator);
        SerializerUtils.writePropertyValue(jsonGenerator, BefBizContextConst.ID, befBizContext.getId());
        SerializerUtils.writePropertyValue(jsonGenerator, BefBizContextConst.CreationDate, befBizContext.getCreationDate());
        if (befBizContext.getItems() != null && befBizContext.getItems().size() > 0) {
            SerializerUtils.writePropertyName(jsonGenerator, BefBizContextConst.Items);
            MapSerialzerUtil.writeMap(jsonGenerator,befBizContext.getItems());
        }
        if (!StringUtils.isEmpty(befBizContext.getParentId())) {
            SerializerUtils.writePropertyValue(jsonGenerator, BefBizContextConst.ParentId, befBizContext.getParentId());
        }
        if (!StringUtils.isEmpty(befBizContext.getSessionId())) {
            SerializerUtils.writePropertyValue(jsonGenerator, BefBizContextConst.SessionID, befBizContext.getSessionId());
        }
        SerializerUtils.writeEndObject(jsonGenerator);
    }
}
