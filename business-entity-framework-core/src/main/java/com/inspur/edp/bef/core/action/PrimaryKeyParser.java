package com.inspur.edp.bef.core.action;

import com.inspur.edp.bef.core.be.BusinessEntity;
import com.inspur.edp.cef.spi.entity.resourceInfo.EntityResInfo;
import com.inspur.edp.cef.spi.entity.resourceInfo.ModelResInfo;
import com.inspur.edp.cef.spi.entity.resourceInfo.builinImpls.CefEntityResInfoImpl;
import io.iec.edp.caf.commons.utils.StringUtils;

/**
 * 主键解析器
 */
public class PrimaryKeyParser {

    /**
     * 根据BusinessEntity获取主键Key
     * @return 不存在时返回默认的ID
     */
    public static String getPrimaryKey(BusinessEntity businessEntity){
        String primaryKey = "ID";
        if(businessEntity==null){
            return primaryKey;
        }
        return getPrimaryKey(businessEntity.getEntityResInfo());
    }

    /**
     * 根据be获取主键LabelId
     * @return
     */
    public static String getPrimaryKey(EntityResInfo entityResInfo){
        String primaryKey = null;
        if(entityResInfo!=null && entityResInfo instanceof CefEntityResInfoImpl) {
            primaryKey = ((CefEntityResInfoImpl)entityResInfo).getPrimaryKey();
        }
        if(StringUtils.isEmpty(primaryKey)){
            primaryKey = "ID";
        }
        return primaryKey;
    }
}
