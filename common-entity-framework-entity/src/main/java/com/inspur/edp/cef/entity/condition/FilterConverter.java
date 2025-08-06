/* Java版临时注释
package com.inspur.edp.cef.entity.condition;


import Newtonsoft.Json.*;

public class FilterConverter
{
	public static String WriteFilterCondition(java.util.ArrayList<FilterCondition> conditions)
	{
		return JsonConvert.SerializeObject(conditions);
	}

	public static java.util.ArrayList<FilterCondition> ReadFilterCondition(String conditions)
	{
		return JsonConvert.<java.util.ArrayList<FilterCondition>>DeserializeObject(conditions);
	}

	public static String WriteSortCondition(java.util.ArrayList<SortCondition> sorts)
	{
		return JsonConvert.SerializeObject(sorts);
	}

	public static java.util.ArrayList<SortCondition> ReadSortCondition(String sorts)
	{
		return JsonConvert.<java.util.ArrayList<SortCondition>>DeserializeObject(sorts);
	}
}
*/