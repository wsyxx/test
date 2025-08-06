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

package com.inspur.edp.cef.repository.adaptoritem;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.entity.condition.EntityFilter;

import java.util.HashMap;
import java.util.List;

public abstract class ExtendAdaptorItem extends AdaptorItem {
    @Override
    public String getQueryFields(EntityFilter entityFilter, HashMap<String, Integer> mapping) {
        boolean usePropertyFilter = false;
        List<String> filterProperties = null;
        if (entityFilter != null && entityFilter.getFieldsFilter() != null && entityFilter.getFieldsFilter().isUseFieldsCondition()) {
            usePropertyFilter = true;
            filterProperties = entityFilter.getFieldsFilter().getFilterFields();
        }
        return buildQueryFields(entityFilter, mapping);
    }

    @Override
    public String getInsertFields(boolean isMultiData) {
        return getInsertFields();
    }

    @Override
    protected String getInsertValues(boolean isMultiData, RefObject<Integer> valuesCount) {
        return getInsertValues(valuesCount);
    }
}
