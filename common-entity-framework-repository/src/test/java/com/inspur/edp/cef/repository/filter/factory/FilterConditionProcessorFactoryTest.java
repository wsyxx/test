package com.inspur.edp.cef.repository.filter.factory;

import com.inspur.edp.cef.api.RefObject;
import com.inspur.edp.cef.api.repository.GspDbDataType;
import com.inspur.edp.cef.entity.condition.ExpressCompareType;
import com.inspur.edp.cef.entity.condition.ExpressValueType;
import com.inspur.edp.cef.entity.condition.FilterCondition;
import com.inspur.edp.cef.repository.filter.*;
import com.inspur.edp.cef.repository.typetransprocesser.VarcharTransProcesser;
import io.iec.edp.caf.boot.context.CAFContext;
import io.iec.edp.caf.commons.dataaccess.DbType;
import org.junit.jupiter.api.Test;
import org.springframework.util.Assert;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;

/**
 * @author: wangmj
 * @date: 2025/1/7
 * @Description:
 **/
public class FilterConditionProcessorFactoryTest {
    @Test
    void testGetProcessor() {
        FilterCondition filterCondition = new FilterCondition();
        filterCondition.setCompare(ExpressCompareType.In);
        filterCondition.setFilterField("code");
        filterCondition.setValue("select id from testTable");

        FilterContext filterContext = new FilterContext();
        filterContext.setFilterCondition(filterCondition);
        FilterConditionProcessor processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof InConditionWithValueProcessor);

        filterCondition.setCompare(ExpressCompareType.In);
        filterCondition.setExpresstype(ExpressValueType.Value);
        List<String> list = new ArrayList<>();
        list.add("1");
        list.add("2");
        filterCondition.setInValues(list);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof InConditionWithInValueProcessor);


        filterCondition.setCompare(ExpressCompareType.In);
        filterCondition.setExpresstype(ExpressValueType.Bql);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof BqlInProcessor);

        filterCondition.setCompare(ExpressCompareType.Is);
        filterCondition.setExpresstype(ExpressValueType.Value);
        //用is和is not的时候，值已经无所谓了
        filterCondition.setValue("123");
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof IsConditionProcessor);

        filterCondition.setCompare(ExpressCompareType.IsNot);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof IsConditionProcessor);

        filterCondition.setCompare(ExpressCompareType.Like);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof LikeProcessor);

        filterCondition.setCompare(ExpressCompareType.LikeIgnoreCase);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof LikeProcessor);

        filterCondition.setCompare(ExpressCompareType.LikeStartWith);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof LikeProcessor);

        filterCondition.setCompare(ExpressCompareType.LikeEndWith);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof LikeProcessor);

        filterCondition.setCompare(ExpressCompareType.NotLike);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof LikeProcessor);

        filterCondition.setCompare(ExpressCompareType.NotLikeStartWith);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof LikeProcessor);

        filterCondition.setCompare(ExpressCompareType.NotLikeEndWith);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof LikeProcessor);

        filterCondition.setCompare(ExpressCompareType.Equal);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof NormalProcessor);

        filterCondition.setCompare(ExpressCompareType.NotEqual);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof NormalProcessor);

        filterCondition.setCompare(ExpressCompareType.Greater);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof NormalProcessor);

        filterCondition.setCompare(ExpressCompareType.GreaterOrEqual);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof NormalProcessor);

        filterCondition.setCompare(ExpressCompareType.Less);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof NormalProcessor);

        filterCondition.setCompare(ExpressCompareType.LessOrEqual);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof NormalProcessor);

        CAFContext mockContext = spy(CAFContext.current);
        try {
            setFinalStatic(CAFContext.class.getDeclaredField("current"), mockContext);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        doReturn(DbType.Oracle).when(mockContext).getDbType();
        filterCondition.setCompare(ExpressCompareType.Equal);
        filterCondition.setFilterField("code");
        filterCondition.setValue("");
        RefObject<Integer> tempRef_paramNum = new RefObject<Integer>(0);
        filterContext = new FilterContext();
        filterContext.setFilterCondition(filterCondition);
        filterContext.setDbColumnName("Code1");
        filterContext.setDataType(GspDbDataType.VarChar);
        filterContext.setParamNum(tempRef_paramNum);
        filterContext.setProcesser(VarcharTransProcesser.getInstacne());
        filterContext.setParameters(new ArrayList<>());
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof IsConditionProcessor);

        filterCondition.setCompare(ExpressCompareType.Like);
        processor = FilterConditionProcessorFactory.getProcessor(filterContext);
        Assert.isTrue(processor instanceof LikeProcessor);
    }

    void setFinalStatic(Field field, Object newValue) throws Exception {
        field.setAccessible(true);
        Field modifiersField = Field.class.getDeclaredField("modifiers");
        modifiersField.setAccessible(true);
        modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        field.set(null, newValue);
    }
}
