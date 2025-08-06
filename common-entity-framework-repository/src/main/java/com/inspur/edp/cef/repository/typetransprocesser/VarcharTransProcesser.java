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

package com.inspur.edp.cef.repository.typetransprocesser;

import com.inspur.edp.cef.api.repository.ITypeTransProcesser;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.repository.utils.FilterUtil;

public class VarcharTransProcesser implements ITypeTransProcesser {
    private static VarcharTransProcesser instance;

    private VarcharTransProcesser() {

    }

    public static VarcharTransProcesser getInstacne() {
        if (instance == null) {
            instance = new VarcharTransProcesser();
        }
        return instance;
    }

    public final Object transType(FilterCondition filter) {
        return FilterUtil.processStringValue(filter);
    }

    /**
     * 如果是关联传递进来，返回的还是关联对象AssoInfo
     * @param value
     * @return
     */
    public final Object transType(Object value) {
        return value;
    }

    @Override
    public Object transType(Object value, boolean isNull) {
        return transType(value);
    }
}
