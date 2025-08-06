package com.inspur.edp.cef.repository.typetransprocesser;

import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.api.repository.ITypeTransProcesser;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.api.utils.GeometryUtil;
import org.locationtech.jts.geom.Geometry;

import java.sql.Connection;

public class GeometryTransProcesser implements ITypeTransProcesser {

    private static GeometryTransProcesser instance;

    private GeometryTransProcesser() {

    }

    public static GeometryTransProcesser getInstacne() {
        if (instance == null) {
            instance = new GeometryTransProcesser();
        }
        return instance;
    }
    @Override
    public Object transType(FilterCondition filter) {
        return this.transType(filter.getValue());
    }

    @Override
    public Object transType(Object value) {
        if(value==null || !(value instanceof Geometry)) {
            return null;
        }
        //参数绑定时，将geometry转为wkt
        return GeometryUtil.geometry2Wkb((Geometry) value);
    }

    @Override
    public Object transType(Object value, boolean isNull) {
        return transType(value);
    }
}
