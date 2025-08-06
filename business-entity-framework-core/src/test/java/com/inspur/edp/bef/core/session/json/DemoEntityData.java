package com.inspur.edp.bef.core.session.json;

import com.inspur.edp.cef.entity.entity.ICefData;
import com.inspur.edp.cef.entity.entity.IEntityData;
import com.inspur.edp.cef.entity.entity.IEntityDataCollection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class DemoEntityData implements IEntityData {

    private final HashMap<String, Object> values = new HashMap<>();
    private String id;

    @Override
    public Object getValue(String field) {
        return this.values.get(field);
    }

    @Override
    public void setValue(String field, Object value) {
        this.values.put(field, value);
    }

    @Override
    public String getID() {
        return id;
    }

    @Override
    public void setID(String id) {
        this.id = id;
    }

    @Override
    public HashMap<String, IEntityDataCollection> getChilds() {
        throw new UnsupportedOperationException();
    }

    @Override
    public ICefData createChild(String s) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void mergeChildData(String s, ArrayList<IEntityData> arrayList) {
        throw new UnsupportedOperationException();
    }

    @Override
    public ICefData copySelf() {
        throw new UnsupportedOperationException();
    }

    @Override
    public ICefData copy() {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<String> getPropertyNames() {
        throw new UnsupportedOperationException();
    }

}
