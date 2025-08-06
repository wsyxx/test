/*
 *    Copyright © OpenAtom Foundation.
 *
 *    Licensed under the Apache License, Version 2.0 (the "License");
 *    you may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS,
 *    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *    See the License for the specific language governing permissions and
 *    limitations under the License.
 */

package com.inspur.edp.cef.entity.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.deser.std.StringDeserializer;
import com.inspur.edp.cef.entity.exception.CefExceptionBase;
import com.inspur.edp.cef.entity.exception.CefRuntimeBaseException;
import com.inspur.edp.cef.entity.exception.ExceptionCode;

import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;

import static com.fasterxml.jackson.core.JsonToken.*;
import static com.fasterxml.jackson.core.JsonToken.END_ARRAY;

public class SerializerUtils {
    //#region 读取Token
    public static void readStartObject(JsonParser parser) {
        JsonToken tokenType = parser.getCurrentToken();
        try {
            switch (tokenType) {
                case START_OBJECT:
                    parser.nextToken();
                    break;
                default:
                    String validateTypeNames = EnumSet.of(START_OBJECT).toString();
                    throwJsonTokenException(validateTypeNames, tokenType.toString());
            }
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1006, e);
        }
    }

    public static void readEndObject(JsonParser parser) {

        JsonToken tokenType = parser.getCurrentToken();
        try {
            switch (tokenType) {
                case END_OBJECT:
                    parser.nextToken();
                    break;
                default:
                    String validateTypeNames = EnumSet.of(END_OBJECT).toString();
                    throwJsonTokenException(validateTypeNames, tokenType.toString());
            }
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1008, e);
        }
    }

    public static void readStartArray(JsonParser parser) {
        JsonToken tokenType = parser.getCurrentToken();
        try {
            switch (tokenType) {
                case START_ARRAY:
                    parser.nextToken();
                    break;
                default:
                    String validateTypeNames = EnumSet.of(START_ARRAY).toString();
                    throwJsonTokenException(validateTypeNames, tokenType.toString());
            }
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1009, e);
        }
    }

    public static void readEndArray(JsonParser parser) {

        JsonToken tokenType = parser.getCurrentToken();
        try {
            switch (tokenType) {
                case END_ARRAY:
                    parser.nextToken();
                    break;
                default:
                    String validateTypeNames = EnumSet.of(END_ARRAY).toString();
                    throwJsonTokenException(validateTypeNames, tokenType.toString());
            }
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1010, e);
        }
    }

    public static boolean readNullObject(JsonParser parser) {

        JsonToken tokenType = parser.getCurrentToken();
        try {
            switch (tokenType) {
                case VALUE_NULL:
                    parser.nextToken();
//                    JsonToken tokenType1=parser.getCurrentToken();
                    return true;
            }
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1011, e);
        }
        return false;
    }
    //#endregion

    //#region 读取基本类型
    public static String readPropertyName(JsonParser parser) {
        JsonToken tokenType = parser.getCurrentToken();
        if (tokenType != FIELD_NAME) {
            throwJsonTokenException(FIELD_NAME.toString(), tokenType.toString());
        }
        String propName = null;
        try {
            propName = parser.getCurrentName();
            parser.nextToken();
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1012, e);
        }
        return propName;
    }

    public static boolean readPropertyValue_boolean(JsonParser parser) {
        return readPropertyValue_boolean(parser, false);
    }

    public static boolean readPropertyValue_boolean(JsonParser parser, boolean defaultValue) {
        JsonToken tokenType = parser.getCurrentToken();
        boolean propValue = defaultValue;
        try {
            switch (tokenType) {
                case VALUE_NULL:
                    break;
                case VALUE_FALSE:
                    propValue = false;
                    break;
                case VALUE_TRUE:
                    propValue = true;
                    break;
                case VALUE_STRING:
                    propValue = Boolean.valueOf(parser.getValueAsString());
                default:
                    String validateTypeNames = EnumSet.of(VALUE_FALSE, VALUE_NULL, VALUE_TRUE, VALUE_STRING).toString();
                    throwJsonTokenException(validateTypeNames, tokenType.toString());
            }
            parser.nextToken();
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1013, e);
        }
        return propValue;
    }

    public static float readPropertyValue_Float(JsonParser parser) {
        return readPropertyValue_Float(parser, 0f);
    }

    public static int readPropertyValue_Integer(JsonParser parser, int defaultValue) {
        JsonToken tokenType = parser.getCurrentToken();
        int propValue = defaultValue;
        try {
            switch (tokenType) {
                case VALUE_NULL:
                    break;
                case VALUE_NUMBER_INT:
                    propValue = parser.getIntValue();
                    break;
                case VALUE_STRING:
                    propValue = Integer.valueOf(parser.getValueAsString());
                    break;
                default:
                    String validateTypeNames = EnumSet.of(VALUE_NUMBER_INT, VALUE_NULL, VALUE_STRING).toString();
                    throwJsonTokenException(validateTypeNames, tokenType.toString());
            }
            parser.nextToken();
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1014, e);
        }
        return propValue;
    }

    public static int readPropertyValue_Integer(JsonParser parser) {
        return readPropertyValue_Integer(parser, 0);
    }

    public static float readPropertyValue_Float(JsonParser parser, float defaultValue) {
        JsonToken tokenType = parser.getCurrentToken();
        float propValue = defaultValue;
        try {
            switch (tokenType) {
                case VALUE_NULL:
                    break;
                case VALUE_NUMBER_FLOAT:
                    propValue = parser.getFloatValue();
                    break;
                case VALUE_STRING:
                    propValue = Float.valueOf(parser.getValueAsString());
                    break;
                default:
                    String validateTypeNames = EnumSet.of(VALUE_NUMBER_FLOAT, VALUE_NULL, VALUE_STRING).toString();
                    throwJsonTokenException(validateTypeNames, tokenType.toString());
            }
            parser.nextToken();
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1015, e);
        }
        return propValue;
    }

    public static <T extends Enum<T>> T readPropertyValue_Enum(JsonParser parser, Class<T> enumClass, T[] enumValues) {
        return readPropertyValue_Enum(parser, enumClass, enumValues, null);
    }

    public static <T extends Enum<T>> T readPropertyValue_Enum(JsonParser parser, Class<T> enumClass, T[] enumValues, T defaultValue) {
        JsonToken tokenType = parser.getCurrentToken();
        T propValue = defaultValue;
        try {
            switch (tokenType) {
                case VALUE_NUMBER_INT:
                    int intValue = parser.getValueAsInt();
                    propValue = enumValues[intValue];
                    break;
                case VALUE_STRING:
                    String stringValue = parser.getValueAsString();
                    propValue = T.valueOf(enumClass, stringValue);
                    break;
                default:
                    String validateTypeNames = EnumSet.of(VALUE_STRING, VALUE_STRING).toString();
                    throwJsonTokenException(validateTypeNames, tokenType.toString());
            }
            parser.nextToken();
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1016, e);
        }
        return propValue;
    }

    public static String readPropertyValue_String(JsonParser parser) {
        return readPropertyValue_String(parser, "");
    }

    public static String readPropertyValue_String(JsonParser parser, String defaultValue) {
        JsonToken tokenType = parser.getCurrentToken();
        String propValue = defaultValue;
        try {
            switch (tokenType) {
                case VALUE_NULL:
                    break;
                case VALUE_STRING:
                    propValue = parser.getValueAsString(propValue);
                    break;
                default:
                    String validateTypeNames = EnumSet.of(VALUE_STRING, VALUE_NULL).toString();
                    throwJsonTokenException(validateTypeNames, tokenType.toString());
            }
            parser.nextToken();
        } catch (IOException e) {
            throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1017, e);
        }
        return propValue;
    }
    //#endregion

//    public static <T extends Enum<T>> EnumSet<T> readEnumSet(JsonParser parser, Class<T> type) {
//        EnumSetDeserializer der = new EnumSetDeserializer(SimpleType.constructUnsafe(type), new CefEnumDeserializer<T>(type));
//
//        EnumSet<T> propValue = EnumSet.noneOf(type);
//        try {
//            EnumSet<?> result = der.deserialize(parser, null);
//            Object[] array = result.();
//            for (int i = 0; i < array.length; i++) {
//                propValue.add(Array);
//            }
//            propValue = der.deserialize(parser, null);
//        } catch (IOException e) {
//            e.printStackTrace();
//        }
//        return propValue;
//    }
//
// EnumSet反序列化供参考，json中存int

//    private EnumSet<ExecutingDataStatus> readGetExecutingDataStatus(JsonParser jsonParser) {
//        EnumSet<ExecutingDataStatus> result = EnumSet.noneOf(ExecutingDataStatus.class);
//        int intValueSum = SerializerUtils.readPropertyValue_Integer(jsonParser);
//        ExecutingDataStatus[] values = ExecutingDataStatus.values();
//        for (int i = values.length - 1; i >= 0; i--) {
//            ExecutingDataStatus value = values[i];
//            if (intValueSum > value.getValue()) {
//                result.add(value);
//                intValueSum -= value.getValue();
//            }
//        }
//        return result;
//    }

    public static ArrayList<String> readStringArray(JsonParser parser) {
        StringDeserializer der = new StringDeserializer();
        ArrayList<String> propValue = new ArrayList<String>();
        readArray(parser, der, propValue, true);
        return propValue;
    }

    public static <T extends Object, TArray extends ArrayList<T>> void readArray(JsonParser parser, JsonDeserializer<T> deserializer, TArray array) {
        readArray(parser, deserializer, array, false);
    }

    public static <T extends Object, TArray extends ArrayList<T>> void readArray(JsonParser parser, JsonDeserializer<T> deserializer, TArray array, boolean next) {
        if (readNullObject(parser)) {
            return;
        }
        readStartArray(parser);
        JsonToken tokentype = parser.getCurrentToken();
        if (tokentype != END_ARRAY) {
            while (parser.getCurrentToken() == tokentype) {
                try {
                    array.add(deserializer.deserialize(parser, null));
                    if (next) {
                        parser.nextToken();
                    }
                } catch (IOException e) {
                    throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1018, e);
                }
            }
        }
        readEndArray(parser);
    }

    //#region 私有方法
    private static void throwJsonTokenException(String validateType, String currentType) {
        String[] message = new String[]{validateType, currentType};
        throw new CefRuntimeBaseException(ExceptionCode.CEF_RUNTIME_1021, message);
    }
}
