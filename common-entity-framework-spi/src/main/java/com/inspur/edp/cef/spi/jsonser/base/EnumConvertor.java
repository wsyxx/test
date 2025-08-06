//Java版临时屏蔽
//package com.inspur.edp.cef.spi.jsonser.base;
//
//import Newtonsoft.Json.*;
//
//public class EnumConvertor extends JsonConverter
//{
//	@Override
//	public void writeJson(JsonWriter writer, Object value, JsonSerializer serializer)
//	{
//		serializer.Serialize(writer, String.valueOf(value));
//	}
//
//	@Override
//	public Object readJson(JsonReader reader, java.lang.Class objectType, Object existingValue, JsonSerializer serializer)
//	{
//		return Enum.Parse(objectType, String.valueOf(reader.getValue()));
//	}
//
//	@Override
//	public boolean CanConvert(java.lang.Class objectType)
//	{
//		if (objectType.isEnum()== true)
//		{
//			return true;
//		}
//		return false;
//	}
//}