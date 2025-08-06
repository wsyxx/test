package com.inspur.edp.cef.variable.core.determination;

import com.inspur.edp.cef.api.dataType.valueObj.ICefValueObjContext;
import com.inspur.edp.cef.entity.entity.ICefData;
import com.inspur.edp.cef.spi.determination.AbstractDeterminationAction;
import com.inspur.edp.cef.variable.api.data.IVariableData;
import com.inspur.edp.cef.variable.api.determination.IVarDeterminationContext;
import com.inspur.edp.cef.variable.core.exception.ExceptionCode;
import com.inspur.edp.cef.variable.core.exception.VariableRunTimeException;

import javax.xml.bind.ValidationException;

public class VarDeterminationContext implements IVarDeterminationContext {
    private IVariableData varData;

    public VarDeterminationContext(ICefValueObjContext nodeContext) {
        this.varData = (IVariableData) nodeContext.getData();
    }
//	private ICefData ICefDeterminationContext.data => data;

    //C# TO JAVA CONVERTER TODO TASK: There is no preprocessor in Java:
    ///#region i18n
    public final String GetEntityI18nName() {
        throw new VariableRunTimeException(ExceptionCode.VARIABLE_RUNTIME_1002);
    }

    public final String GetPropertyI18nName(String labelID) {
        throw new VariableRunTimeException(ExceptionCode.VARIABLE_RUNTIME_1002);
    }

    public final String GetRefPropertyI18nName(String labelID, String refLabelID) {
        throw new VariableRunTimeException(ExceptionCode.VARIABLE_RUNTIME_1002);
    }

    public final String GetEnumValueI18nDisplayName(String labelID, String enumKey) {
        throw new VariableRunTimeException(ExceptionCode.VARIABLE_RUNTIME_1002);
    }

//C# TO JAVA CONVERTER TODO TASK: There is no preprocessor in Java:
    ///#endregion

    public IVariableData getVarData() {
        return varData;
    }

    public IVariableData getData() {
        return varData;
    }

    public String getEntityI18nName() {
        return null;
    }

    public String getPropertyI18nName(String s) {
        return null;
    }

    public String getRefPropertyI18nName(String s, String s1) {
        return null;
    }

    public String getEnumValueI18nDisplayName(String s, String s1) {
        return null;
    }
}