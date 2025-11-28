package com.sulin.code.beantojson.action;

import com.sulin.code.beantojson.bean.BeanFieldInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BeanToJsonSchema extends BeanToJson {
    private static final String SCHEMA_TYPE_STRING = "string";
    private static final String SCHEMA_TYPE_ARRAY = "array";
    private static final String SCHEMA_TYPE_OBJECT = "object";
    private static final String SCHEMA_TYPE_NUMBER = "number";
    private static final String SCHEMA_TYPE_BOOLEAN = "boolean";

    private static final String SCHEMA_NODE_TYPE = "type";
    private static final String SCHEMA_NODE_TITLE = "title";
    private static final String SCHEMA_NODE_ITEMS = "items";
    private static final String SCHEMA_NODE_ENUM = "enum";
    private static final String SCHEMA_NODE_PROPERTIES = "properties";

    private final static Map<String, String> beanType2SchemaType = new HashMap<>();

    private static void put(String schemaType, String... beanTypes) {
        for (String beanType : beanTypes) {
            beanType2SchemaType.put(beanType, schemaType);
        }
    }

    private static String getSchemaType(String beanType) {
        if (beanType.contains("List") || beanType.contains("[]")) {
            return SCHEMA_TYPE_ARRAY;
        }
        return beanType2SchemaType.getOrDefault(beanType, SCHEMA_TYPE_OBJECT);
    }

    static {
        put(SCHEMA_TYPE_STRING, "byte", "char", "short", "String", "enum");
        put(SCHEMA_TYPE_NUMBER, "int", "long", "float", "double", "Integer", "Long", "Double", "Float", "BigDecimal");
        put(SCHEMA_TYPE_BOOLEAN, "boolean", "Boolean");
    }

    @Override
    protected String actionName() {
        return "JsonSchema";
    }

    @Override
    protected String toStringHook(List<BeanFieldInfo> fields) {
        return gson.toJson(Map.of(SCHEMA_NODE_TYPE, SCHEMA_TYPE_OBJECT, SCHEMA_NODE_PROPERTIES, converterToJsonMap(fields)));
    }

    protected Map<String, Object> converterToJsonMap(List<BeanFieldInfo> fields) {
        Map<String, Object> propertiesMap = new HashMap<>();

        if (fields == null || fields.isEmpty()) {
            return Map.of(SCHEMA_NODE_TYPE, SCHEMA_TYPE_OBJECT);
        }

        for (BeanFieldInfo bean : fields) {
            String schemaType = getSchemaType(bean.getType());
            BeanFieldInfo.TypeClassify typeClassify = bean.getTypeClassify();
            Map<String, Object> inProperties = new HashMap<>();
            //类型
            inProperties.put(SCHEMA_NODE_TYPE, schemaType);
            //注释
            if (bean.getComment() != null && !bean.getComment().isEmpty()) {
                inProperties.put(SCHEMA_NODE_TITLE, bean.getComment());
            }
            //是否需要枚举
            if (bean.getEnumValues() != null && !bean.getEnumValues().isEmpty()) {
                inProperties.put(SCHEMA_NODE_ENUM, bean.getEnumValues());
            }
            //如果是array
            if (typeClassify == BeanFieldInfo.TypeClassify.ARRAY) {
                //要区分是基本类型array 还是 object
                //所以需要判断beanType的泛型类型 List<T> 或者 T[]
                String deepSchemaType = getSchemaType(bean.getDeepType());
                BeanFieldInfo.TypeClassify deepTypeClassify = bean.getDeepTypeClassify();
                if (deepTypeClassify == BeanFieldInfo.TypeClassify.BASE) {
                    inProperties.put(SCHEMA_NODE_ITEMS, Map.of(SCHEMA_NODE_TYPE, deepSchemaType));
                }
                if (deepTypeClassify == BeanFieldInfo.TypeClassify.OBJECT) {
                    inProperties.put(SCHEMA_NODE_ITEMS, Map.of(SCHEMA_NODE_TYPE, SCHEMA_TYPE_OBJECT, SCHEMA_NODE_PROPERTIES, converterToJsonMap(bean.getEmbeddedFields())));
                }
            }
            //object
            if (typeClassify == BeanFieldInfo.TypeClassify.OBJECT) {
                inProperties.put(SCHEMA_NODE_PROPERTIES, converterToJsonMap(bean.getEmbeddedFields()));
            }
            propertiesMap.put(bean.getFieldName(), inProperties);
        }
        return propertiesMap;
    }
}
