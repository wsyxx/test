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
 * @date: 2025/3/6
 * @Description:
 **/
public class NormalProcessorTest {

    /**
     * 测试Oracle数据库，过滤条件为空时的处理
     */
    @Test
    public void testOracleEmptyGetSqlConditionSnippet(){
        CAFContext mockContext = spy(CAFContext.current);
        try {
            setFinalStatic(CAFContext.class.getDeclaredField("current"), mockContext);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        doReturn(DbType.Oracle).when(mockContext).getDbType();
        FilterCondition filterCondition = new FilterCondition();
        filterCondition.setCompare(ExpressCompareType.Equal);
        filterCondition.setFilterField("code");
        filterCondition.setValue("");
        RefObject<Integer> tempRef_paramNum = new RefObject<Integer>(0);
        FilterContext filterContext = new FilterContext();
        filterContext.setFilterCondition(filterCondition);
        filterContext.setDbColumnName("Code1");
        filterContext.setDataType(GspDbDataType.VarChar);
        filterContext.setParamNum(tempRef_paramNum);
        filterContext.setProcesser(VarcharTransProcesser.getInstacne());
        filterContext.setParameters(new ArrayList<>());
        FilterConditionProcessor processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        String sql = processor.getSqlConditionSnippet();
        Assert.isTrue(sql.equals("Code1 IS NULL"));


        filterCondition.setCompare(ExpressCompareType.Like);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        sql = processor.getSqlConditionSnippet();
        Assert.isTrue(sql.equals("Code1 like  ?0 "));

        filterContext.setDataType(GspDbDataType.Clob);
        filterContext.setParamNum(new RefObject<Integer>(0));
        filterCondition.setCompare(ExpressCompareType.Equal);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        sql = processor.getSqlConditionSnippet();
        Assert.isTrue(sql.equals("to_char(substr(Code1,0,4000))  =  ?0 "));

        filterContext.setParamNum(new RefObject<Integer>(0));
        doReturn(DbType.SQLServer).when(mockContext).getDbType();
        sql = processor.getSqlConditionSnippet();
        Assert.isTrue(sql.equals("convert(nvarchar(max),Code1)  =  ?0 "));

        filterCondition.setCompare(ExpressCompareType.Like);
        filterContext.setParamNum(new RefObject<Integer>(0));
        doReturn(DbType.PgSQL).when(mockContext).getDbType();
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        sql = processor.getSqlConditionSnippet();
        Assert.isTrue(sql.equals("Code1 like  ?0 "));
    }

    void setFinalStatic(Field field, Object newValue) throws Exception {
        field.setAccessible(true);
        Field modifiersField = Field.class.getDeclaredField("modifiers");
        modifiersField.setAccessible(true);
        modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        field.set(null, newValue);
    }

}
