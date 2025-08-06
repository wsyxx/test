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

package com.inspur.edp.bef.core.action.determination.basetypes.childtrans;

import com.inspur.edp.bef.api.be.IBENodeEntity;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.cef.entity.changeset.Util;

public class BeChildTransAfterSaveDtmAdapter extends BefChildTransDtmAdapter<IChangeDetail> {

    public BeChildTransAfterSaveDtmAdapter(String name, String childCode) {
        super(name, childCode, ChildChangeTransWithDeletedIterator);
    }

    @Override
    public boolean canExecute(IChangeDetail change) {
        return Util.containsChild(change, getChildCode());
    }

    @Override
    protected void doExecute(IBENodeEntity itemEntity, IChangeDetail item) {
        itemEntity.afterSaveDeterminate(item);
    }
}
