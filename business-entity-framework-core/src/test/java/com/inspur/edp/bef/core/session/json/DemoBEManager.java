package com.inspur.edp.bef.core.session.json;

import com.inspur.edp.bef.api.be.IBusinessEntity;
import com.inspur.edp.bef.core.be.BEManager;
import com.inspur.edp.bef.core.be.builtinimpls.BefBuiltInManager;
import com.inspur.edp.bef.core.be.builtinimpls.BefManagerCacheInfo;
import com.inspur.edp.bef.spi.entity.AbstractBizEntityDeSerializer;
import com.inspur.edp.bef.spi.entity.AbstractBizEntitySerializer;
import com.inspur.edp.bef.spi.entity.CodeRuleInfo;
import com.inspur.edp.bef.spi.entity.builtinimpls.BefEntityResInfoImpl;
import com.inspur.edp.bef.spi.entity.builtinimpls.BefModelResInfoImpl;
import com.inspur.edp.cef.api.dataType.base.IAccessorCreator;
import com.inspur.edp.cef.spi.entity.resourceInfo.builinImpls.CefModelResInfoImpl;
import com.inspur.edp.cef.spi.jsonser.abstractcefchange.AbstractCefChangeJsonDeserializer;
import com.inspur.edp.cef.spi.jsonser.abstractcefchange.AbstractCefChangeSerializer;

import java.util.HashMap;

public class DemoBEManager extends BefBuiltInManager {

    @Override
    protected IBusinessEntity createBusinessEntity(String id) {
        return new DemoBusinessEntity(id);
    }

    @Override
    protected BefManagerCacheInfo getManagerCacheInfo() {
        return new BefManagerCacheInfo();
    }

    /**
     * 对于生成型BE，modelResInfo是生成的Manager中用static volatile修饰的一个静态类变量，保证全局唯一
     * 对于解析型：也是从自定义的内存缓存中获取的BefManagerCacheInfo，保证唯一
     *
     * @return
     */
    @Override
    public CefModelResInfoImpl getCefModelResourceInfo() {
        BefModelResInfoImpl resInfo = new BefModelResInfoImpl("su1","aa","bb");
        return resInfo;
    }

    @Override
    public IAccessorCreator getAccessorCreator() {
        return null;
    }
}
