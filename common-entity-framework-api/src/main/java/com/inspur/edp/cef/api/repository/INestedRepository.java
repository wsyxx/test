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

package com.inspur.edp.cef.api.repository;


import com.inspur.edp.cef.api.manager.ICefDataTypeManager;
import com.inspur.edp.cef.api.repository.readerWriter.ICefReader;
import com.inspur.edp.cef.entity.entity.ICefData;

import java.util.HashMap;

public interface INestedRepository {
    ICefData readData(ICefReader reader);

    /**
     * 根据持久化列名获取持久化值
     *
     * @param colName 持久化列名
     */
    Object getPersistenceValue(String colName, ICefData data);

    Object getPersistenceValue(String colName, ICefData data, boolean isNull);

    ICefDataTypeManager getManager();

    HashMap<String, String> getAssosPropDBMapping(String propName);
}
