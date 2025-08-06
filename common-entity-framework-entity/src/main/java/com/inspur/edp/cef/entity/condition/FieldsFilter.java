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

package com.inspur.edp.cef.entity.condition;

import java.util.ArrayList;
import java.util.List;

public class FieldsFilter implements Cloneable {
    private boolean useFieldsCondition = false;
    private List<String> filterFields = new ArrayList<>();

    public FieldsFilter(boolean useFieldsCondition) {
        this.useFieldsCondition = useFieldsCondition;
    }

    public FieldsFilter() {
    }

    public static FieldsFilter mergeFieldsFilter(FieldsFilter source, FieldsFilter target) {
        if (source == null)
            return target;
        if (target == null)
            return source;
        //todo 谨慎修改!! 这个地方的处理逻辑是:如果source源条件没有启用字段过滤属性，不管target有没有启用，将target设置为不启用字段过滤，
        //以上逻辑会导致丢失target的isUseFieldsCondition属性
        //目前识别到的调用点：检索前条件合并、帮助中条件合并
        if (source.isUseFieldsCondition() == false) {
            target.setUseFieldsCondition(false);
            return target;
        }
        if (target.isUseFieldsCondition() == false)
            return target;
        for (String field : source.filterFields) {
            if (target.filterFields.contains(field))
                continue;
            target.filterFields.add(field);
        }
        return target;
    }

    public boolean isUseFieldsCondition() {
        return useFieldsCondition;
    }

    public void setUseFieldsCondition(boolean useFieldsCondition) {
        this.useFieldsCondition = useFieldsCondition;
    }

    public List<String> getFilterFields() {
        return filterFields;
    }

    @Override
    public FieldsFilter clone() {
        try {
            FieldsFilter clone = (FieldsFilter) super.clone();
            // copy mutable state here, so the clone can't change the internals of the original
            if (filterFields != null) {
                clone.filterFields = new ArrayList<>(filterFields);
            }
            return clone;
        } catch (CloneNotSupportedException e) {
            // this shouldn't happen, since we are Cloneable
            throw new InternalError(e);
        }
    }
}
