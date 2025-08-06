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

package com.inspur.edp.cef.spi.entity;

import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.cef.entity.entity.ICefData;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.api.dataType.action.IDataTypeActionExecutor;
import com.inspur.edp.cef.api.dataType.base.ICefDataType;
import com.inspur.edp.cef.api.dataType.entity.ICefEntity;
import com.inspur.edp.cef.api.dataType.entity.ICefEntityContext;

public class CefEntityContext implements ICefEntityContext {
    private IEntityData privateData;

    private ICefEntity privateDataType;


    private IChangeDetail privateChange;

    public IChangeDetail getChange() {
        return privateChange;
    }

    public void setChange(IChangeDetail value) {
        privateChange = value;
    }

    //public IChangesetManager ChangesetManager { get; set; }

    //public IBufferManager BufferManager { get; set; }


    ///#region Explicit Impl
    public ICefEntity getDataType() {
        return privateDataType;
    }

    public void setDataType(ICefDataType value) {
        privateDataType = (ICefEntity) value;
    }

    public void setDataType(ICefEntity value) {
        privateDataType = value;
    }

    public <T> IDataTypeActionExecutor<T> getActionExecutor() {
        return null;
    }

    public IEntityData getData() {
        return privateData;
    }

    public void setData(ICefData value) {
        privateData = (IEntityData) value;
    }

    public void setData(IEntityData value) {
        privateData = value;
    }
}
