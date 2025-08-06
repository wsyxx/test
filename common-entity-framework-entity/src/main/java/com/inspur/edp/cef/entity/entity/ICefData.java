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

package com.inspur.edp.cef.entity.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.inspur.edp.caf.cef.rt.api.CommonData;

public interface ICefData extends CommonData {
    /**
     * 获取实体数据上指定属性的属性值//权限,repository用
     *
     * @param propName 属性的名称
     * @return 属性的值<see cref = " object " />
     */
    Object getValue(String propName);

    @JsonIgnore
    ICefData copySelf();

    @JsonIgnore
    ICefData copy();

    @JsonIgnore
    java.util.List<String> getPropertyNames();

    void setValue(String propName, Object value);
}
