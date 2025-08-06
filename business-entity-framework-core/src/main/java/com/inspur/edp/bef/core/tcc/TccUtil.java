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

package com.inspur.edp.bef.core.tcc;

import com.inspur.edp.caf.transaction.api.annoation.tcc.BusinessActionContext;
import io.iec.edp.caf.commons.core.SerializerFactory;
import io.iec.edp.caf.commons.core.api.DataSerializer;
import io.iec.edp.caf.commons.core.enums.SerializeType;
import io.iec.edp.caf.commons.utils.StringUtils;

import java.util.Objects;


public class TccUtil {

    private static final DataSerializer dataSerializer = SerializerFactory.getSerializer(SerializeType.Json);

    private static final String paramKey_Value = "BefTccValue";
    private static final String paramKey_SessionId = "BefTccSessionId";


    public static BefTccParam getTccParam(BusinessActionContext context) {
        Objects.requireNonNull(context);

        String sessionId = context.getParameter(paramKey_SessionId, String.class);
        if (StringUtils.isEmpty(sessionId))
            return null;

        String value = context.getParameter(paramKey_Value, String.class);
        BefTccParam rez = dataSerializer.deserialize(value, BefTccParam.class);
        rez.setSessionId(sessionId);
        return rez;
    }

    public static void putTccParam(BusinessActionContext context, BefTccParam param) {
        context.putParameter(paramKey_SessionId, param.getSessionId());
        String befTccParamStr = dataSerializer.serializeToString(param);
        context.putParameter(paramKey_Value, befTccParamStr);
    }
}
