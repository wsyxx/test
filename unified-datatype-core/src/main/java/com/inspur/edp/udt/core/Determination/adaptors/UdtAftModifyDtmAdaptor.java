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

package com.inspur.edp.udt.core.Determination.adaptors;

import com.inspur.edp.cef.entity.changeset.ChangeType;
import com.inspur.edp.cef.entity.changeset.ChildElementsTuple;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.cef.entity.changeset.Util;

import java.util.List;

public class UdtAftModifyDtmAdaptor extends UdtBaseDtmAdaptor {

    private final List<String> elements;

    public UdtAftModifyDtmAdaptor(String name, Class type) {
        this(name, type, null);
    }

    public UdtAftModifyDtmAdaptor(String name, Class type, List<String> elements) {
        super(name, type);
        this.elements = elements;
    }

    @Override
    public boolean canExecute(IChangeDetail iChangeDetail) {
        return elements == null || (iChangeDetail != null && Util.containsAny(iChangeDetail, elements));
    }
}
