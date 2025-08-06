package com.inspur.edp.bef.core.session.json;

import com.inspur.edp.bef.core.be.BusinessEntity;

public class DemoBusinessEntity extends BusinessEntity {
    protected DemoBusinessEntity(String dataId) {
        super(dataId);
    }

    @Override
    public String getNodeCode() {
        return "ItemCodePerf";
    }
}
