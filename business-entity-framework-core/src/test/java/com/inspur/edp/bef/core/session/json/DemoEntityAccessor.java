package com.inspur.edp.bef.core.session.json;

import com.inspur.edp.cef.entity.accessor.base.AccessorBase;
import com.inspur.edp.cef.entity.accessor.base.IAccessor;
import com.inspur.edp.cef.entity.accessor.entity.EntityAccessor;
import com.inspur.edp.cef.entity.changeset.IChangeDetail;
import com.inspur.edp.cef.entity.entity.ICefData;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.entity.entity.IEntityDataCollection;

import java.util.HashMap;

public class DemoEntityAccessor extends EntityAccessor {
    protected DemoEntityAccessor(IEntityData data) {
        super(data);
    }

    @Override
    public IAccessor getRoot() {
        return null;
    }

    @Override
    public boolean getIsReadonly() {
        return false;
    }

    @Override
    protected void acceptChangeCore(IChangeDetail change) {

    }

    @Override
    public Object getValue(String propName) {
        return getInnerData().getValue(propName);
    }

    @Override
    public void setValue(String propName, Object value) {
        getInnerData().setValue(propName,value);
    }

    @Override
    protected AccessorBase createNewObject() {
        return null;
    }

    @Override
    public String getNodeCode() {
        return null;
    }

    @Override
    public HashMap<String, IEntityDataCollection> getChilds() {
        return null;
    }

    @Override
    public ICefData createChild(String childCode) {
        return null;
    }

    @Override
    public IEntityDataCollection createAndSetChildCollection(String childCode) {
        return null;
    }

    @Override
    public void setID(String value) {

    }
}
