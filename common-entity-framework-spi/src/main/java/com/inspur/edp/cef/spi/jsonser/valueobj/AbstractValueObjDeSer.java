//package com.inspur.edp.cef.spi.jsonser.valueobj;
//
//import com.fasterxml.jackson.core.JsonParser;
//import com.fasterxml.jackson.databind.DeserializationContext;
//import com.inspur.edp.cef.entity.entity.ICefData;
//import com.inspur.edp.cef.entity.entity.IValueObjData;
//import com.inspur.edp.cef.spi.jsonser.abstractcefchange.AbstractCefDataDeSerItem;
//
//public abstract class AbstractValueObjDeSer extends AbstractCefDataDeSerItem {
//
//    public abstract boolean ReadEntityBasicInfo(JsonParser p, DeserializationContext ctxt, IValueObjData data, String propertyName);
//
//    @Override
//    public  boolean readEntityBasicInfo(JsonParser p, DeserializationContext ctxt, ICefData data, String propertyName)
//    {return ReadEntityBasicInfo(p,ctxt, (IValueObjData)data, propertyName);}
//
//    ///#endregion
//
//}
