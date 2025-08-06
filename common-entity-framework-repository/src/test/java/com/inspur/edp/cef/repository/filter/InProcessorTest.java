package com.inspur.edp.cef.repository.filter;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.entity.condition.ExpressCompareType;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.repository.filter.factory.FilterConditionProcessorFactory;
import com.inspur.edp.cef.repository.typetransprocesser.VarcharTransProcesser;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.commons.dataaccess.DbType;
import org.junit.jupiter.api.Test;
import org.springframework.util.Assert;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

/**
 * @author: wangmj
 * @date: 2025/1/7
 * @Description:
 **/
public class InProcessorTest {

    /**
     * 测试in的value子查询
     */
    @Test
    public void testInSubQueryGetSqlConditionSnippet(){
        CAFContext mockContext = spy(CAFContext.current);
        try {
            setFinalStatic(CAFContext.class.getDeclaredField("current"), mockContext);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        doReturn(DbType.Oracle).when(mockContext).getDbType();
        FilterCondition filterCondition = new FilterCondition();
        filterCondition.setCompare(ExpressCompareType.In);
        filterCondition.setFilterField("code");
        filterCondition.setValue("select id from testTable");
        RefObject<Integer> tempRef_paramNum = new RefObject<Integer>(0);
        FilterContext filterContext = new FilterContext();
        filterContext.setFilterCondition(filterCondition);
        filterContext.setDbColumnName("Code1");
        filterContext.setDataType(GspDbDataType.VarChar);
        filterContext.setParamNum(tempRef_paramNum);
        filterContext.setProcesser(VarcharTransProcesser.getInstacne());
        FilterConditionProcessor processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        String sql = processor.getSqlConditionSnippet();
        Assert.isTrue(sql.equals("(Code1 IN(select id from testTable))"));
    }

    /**
     * 测试in的value条件传值
     */
    @Test
    public void testInWithValueGetSqlConditionSnippet(){
        CAFContext mockContext = spy(CAFContext.current);
        try {
            setFinalStatic(CAFContext.class.getDeclaredField("current"), mockContext);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        doReturn(DbType.Oracle).when(mockContext).getDbType();
        FilterCondition filterCondition = new FilterCondition();
        filterCondition.setCompare(ExpressCompareType.In);
        filterCondition.setFilterField("code");
        filterCondition.setValue("1\r\n2\r\n3");
        RefObject<Integer> tempRef_paramNum = new RefObject<Integer>(0);
        FilterContext filterContext = new FilterContext();
        filterContext.setFilterCondition(filterCondition);
        filterContext.setDbColumnName("Code1");
        filterContext.setDataType(GspDbDataType.VarChar);
        filterContext.setParamNum(tempRef_paramNum);
        filterContext.setProcesser(VarcharTransProcesser.getInstacne());
        FilterConditionProcessor processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        String sql = processor.getSqlConditionSnippet();
        Assert.isTrue(sql.equals("(Code1 IN('1','2','3'))"));

        //测试整数的In
        filterCondition.setValue("1\r\n2\r\n3");
        filterContext.setDataType(GspDbDataType.Int);
        sql = processor.getSqlConditionSnippet();
        Assert.isTrue(sql.equals("(Code1 IN(1,2,3))"));
    }


    void setFinalStatic(Field field, Object newValue) throws Exception {
        field.setAccessible(true);
        Field modifiersField = Field.class.getDeclaredField("modifiers");
        modifiersField.setAccessible(true);
        modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        field.set(null, newValue);
    }

}
