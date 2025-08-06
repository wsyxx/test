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

package com.inspur.edp.cef.core.data;

import com.inspur.edp.cef.entity.condition.SortCondition;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.spi.entity.resourceInfo.builinImpls.CefEntityResInfoImpl;

import java.util.Iterator;
import java.util.List;
import java.util.Objects;

public class EntityDataCollection extends com.inspur.edp.cef.entity.entity.EntityDataCollection {

    private final CefEntityResInfoImpl resInfo;

    public EntityDataCollection() {
        this.resInfo = null;
    }

    public EntityDataCollection(CefEntityResInfoImpl resInfo) {
        Objects.requireNonNull(resInfo, "resInfo");

        this.resInfo = resInfo;
    }

    @Override
    public Iterator<IEntityData> iterator() {
//        List<SortCondition> extenalSortCondition = getExtenalSortCondition();
//        if (extenalSortCondition != null && !extenalSortCondition.isEmpty()) {
//            return innerGetAll().stream().sorted(new EntityDataCollectionComparator(extenalSortCondition)).iterator();
//        }
        List<SortCondition> sorts = getSorts();
        if (sorts == null || sorts.isEmpty()) {
            return super.iterator();
        }
        return innerGetAll().stream().sorted(new EntityDataCollectionComparator(sorts)).iterator();
    }

    private List<SortCondition> getSorts() {
        if (resInfo == null) {
            return null;
        }

        return resInfo.getSorts();
    }

    public List<SortCondition> getExtenalSortCondition() {
        return extenalSortCondition;
    }

    public void setExtenalSortCondition(List<SortCondition> extenalSortCondition) {
        this.extenalSortCondition = extenalSortCondition;
    }

    /**
     * 额外设置的排序条件
     */
    private List<SortCondition> extenalSortCondition;
}
